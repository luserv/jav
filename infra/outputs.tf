output "resource_group" {
  value = azurerm_resource_group.main.name
}

output "app_name" {
  value = azurerm_linux_web_app.main.name
}

output "app_url" {
  value = "https://${azurerm_linux_web_app.main.default_hostname}"
}

output "registry" {
  value = azurerm_container_registry.main.name
}

output "api_client_id" {
  value = azuread_application.api.client_id
}

output "deploy_client_id" {
  value = azurerm_user_assigned_identity.deploy.client_id
}

output "log_workspace_id" {
  value = azurerm_log_analytics_workspace.main.workspace_id
}
