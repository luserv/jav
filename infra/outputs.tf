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
