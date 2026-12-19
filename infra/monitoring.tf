resource "azurerm_log_analytics_workspace" "main" {
  name                = "log-${local.name}"
  resource_group_name = azurerm_resource_group.main.name
  location            = azurerm_resource_group.main.location
  sku                 = "PerGB2018"
  retention_in_days   = 30
  daily_quota_gb      = 0.15 # about 4.5 GB a month, so a log flood cannot run up the bill
  tags                = local.tags
}

resource "azurerm_application_insights" "main" {
  name                         = "appi-${local.name}"
  resource_group_name          = azurerm_resource_group.main.name
  location                     = azurerm_resource_group.main.location
  workspace_id                 = azurerm_log_analytics_workspace.main.id
  application_type             = "java"
  local_authentication_enabled = false # telemetry needs the managed identity, not just the connection string
  tags                         = local.tags
}

resource "azurerm_role_assignment" "telemetry_write" {
  scope                = azurerm_application_insights.main.id
  role_definition_name = "Monitoring Metrics Publisher"
  principal_id         = azurerm_user_assigned_identity.app.principal_id
}

resource "azurerm_monitor_diagnostic_setting" "app" {
  name                       = "logs"
  target_resource_id         = azurerm_linux_web_app.main.id
  log_analytics_workspace_id = azurerm_log_analytics_workspace.main.id

  dynamic "enabled_log" {
    for_each = ["AppServiceHTTPLogs", "AppServiceConsoleLogs", "AppServicePlatformLogs"]
    content {
      category = enabled_log.value
    }
  }
}

resource "azurerm_monitor_diagnostic_setting" "vault" {
  name                       = "logs"
  target_resource_id         = azurerm_key_vault.main.id
  log_analytics_workspace_id = azurerm_log_analytics_workspace.main.id

  enabled_log {
    category = "AuditEvent"
  }
}

resource "azurerm_monitor_action_group" "email" {
  name                = "ag-${local.name}"
  resource_group_name = azurerm_resource_group.main.name
  short_name          = "tramites"
  tags                = local.tags

  email_receiver {
    name                    = "owner"
    email_address           = var.budget_email
    use_common_alert_schema = true
  }
}

resource "azurerm_monitor_metric_alert" "health" {
  name                = "app-caida"
  description         = "La app no responde en /actuator/health."
  resource_group_name = azurerm_resource_group.main.name
  scopes              = [azurerm_linux_web_app.main.id]
  severity            = 1
  frequency           = "PT1M"
  window_size         = "PT5M"
  tags                = local.tags

  criteria {
    metric_namespace = "Microsoft.Web/sites"
    metric_name      = "HealthCheckStatus"
    aggregation      = "Average"
    operator         = "LessThan"
    threshold        = 100
  }

  action {
    action_group_id = azurerm_monitor_action_group.email.id
  }
}

# A deleted role once took the app down: it could no longer pull its image.
resource "azurerm_monitor_activity_log_alert" "role_deleted" {
  name                = "rol-borrado"
  description         = "Se borró una asignación de rol del proyecto."
  resource_group_name = azurerm_resource_group.main.name
  location            = "global"
  scopes              = [azurerm_resource_group.main.id]
  tags                = local.tags

  criteria {
    category       = "Administrative"
    operation_name = "Microsoft.Authorization/roleAssignments/delete"
    statuses       = ["Succeeded"]
  }

  action {
    action_group_id = azurerm_monitor_action_group.email.id
  }
}

locals {
  log_alerts = {
    # app-caida stays quiet here: Azure sends no health metric until the app has started.
    arranque-fallido = {
      description = "La app no logró arrancar."
      severity    = 1
      query       = <<-KQL
        AppServicePlatformLogs
        | where Message has "startup probe failed"
      KQL
    }
    errores-servidor = {
      description = "Más de 5 respuestas 5xx en 15 minutos."
      severity    = 2
      query       = <<-KQL
        AppServiceHTTPLogs
        | where ScStatus >= 500
        | summarize Errores = count()
        | where Errores > 5
      KQL
    }
    prueba-de-codigos = {
      description = "Una IP probó más de 20 códigos de seguimiento que no existen en 15 minutos."
      severity    = 2
      query       = <<-KQL
        AppServiceHTTPLogs
        | where CsUriStem == "/api/tramites/consulta" and ScStatus == 404
        | summarize Intentos = count() by CIp
        | where Intentos > 20
      KQL
    }
  }
}

resource "azurerm_monitor_scheduled_query_rules_alert_v2" "logs" {
  for_each             = local.log_alerts
  name                 = each.key
  description          = each.value.description
  resource_group_name  = azurerm_resource_group.main.name
  location             = azurerm_resource_group.main.location
  scopes               = [azurerm_log_analytics_workspace.main.id]
  severity             = each.value.severity
  evaluation_frequency = "PT15M"
  window_duration      = "PT15M"
  # The log tables appear with the first logs, after this rule is created.
  skip_query_validation = true
  tags                  = local.tags

  criteria {
    query                   = each.value.query
    time_aggregation_method = "Count"
    operator                = "GreaterThan"
    threshold               = 0
  }

  action {
    action_groups = [azurerm_monitor_action_group.email.id]
  }
}
