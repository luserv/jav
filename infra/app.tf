resource "azurerm_container_registry" "main" {
  name                = "acr${replace(local.name, "-", "")}"
  resource_group_name = azurerm_resource_group.main.name
  location            = azurerm_resource_group.main.location
  sku                 = "Basic"
  admin_enabled       = false
  tags                = local.tags
}

resource "azurerm_service_plan" "main" {
  name                = "asp-${local.name}"
  resource_group_name = azurerm_resource_group.main.name
  location            = azurerm_resource_group.main.location
  os_type             = "Linux"
  sku_name            = "B1" # F1 has no VNet integration
  tags                = local.tags
}

resource "azurerm_linux_web_app" "main" {
  name                      = "app-${local.name}"
  resource_group_name       = azurerm_resource_group.main.name
  location                  = azurerm_resource_group.main.location
  service_plan_id           = azurerm_service_plan.main.id
  virtual_network_subnet_id = azurerm_subnet.app.id
  https_only                = true
  tags                      = local.tags

  key_vault_reference_identity_id                = azurerm_user_assigned_identity.app.id
  ftp_publish_basic_authentication_enabled       = false
  webdeploy_publish_basic_authentication_enabled = false

  identity {
    type         = "UserAssigned"
    identity_ids = [azurerm_user_assigned_identity.app.id]
  }

  site_config {
    minimum_tls_version                           = "1.2"
    ftps_state                                    = "Disabled"
    health_check_path                             = "/actuator/health"
    health_check_eviction_time_in_min             = 10
    container_registry_use_managed_identity       = true
    container_registry_managed_identity_client_id = azurerm_user_assigned_identity.app.client_id

    application_stack {
      docker_registry_url = "https://${azurerm_container_registry.main.login_server}"
      docker_image_name   = "api:${var.image_tag}"
    }
  }

  app_settings = {
    WEBSITES_PORT = "8080"
    CEDULA_KEY    = "@Microsoft.KeyVault(SecretUri=${azurerm_key_vault.main.vault_uri}secrets/${azapi_resource.cedula_key.name})"
    JWT_ISSUER    = "https://login.microsoftonline.com/${data.azurerm_client_config.current.tenant_id}/v2.0"
    JWT_AUDIENCE  = azuread_application.api.client_id
    DB_URL = join(";", [
      "jdbc:sqlserver://${azurerm_mssql_server.main.fully_qualified_domain_name}:1433",
      "databaseName=${azurerm_mssql_database.main.name}",
      "encrypt=true",
      "authentication=ActiveDirectoryManagedIdentity",
      "msiClientId=${azurerm_user_assigned_identity.app.client_id}",
    ])
  }

  depends_on = [
    azurerm_role_assignment.acr_pull,
    azurerm_role_assignment.vault_read,
    azurerm_private_endpoint.main,
    azurerm_private_dns_zone_virtual_network_link.main,
  ]
}
