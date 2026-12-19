resource "azurerm_mssql_server" "main" {
  name                          = "sql-${local.name}"
  resource_group_name           = azurerm_resource_group.main.name
  location                      = azurerm_resource_group.main.location
  version                       = "12.0"
  minimum_tls_version           = "1.2"
  public_network_access_enabled = false
  tags                          = local.tags

  # shortcut: the app identity is the SQL admin, because CREATE USER needs a client inside the VNet.
  # Split into admin group + limited user when the pipeline has a runner in the VNet.
  azuread_administrator {
    login_username              = azurerm_user_assigned_identity.app.name
    object_id                   = azurerm_user_assigned_identity.app.principal_id
    azuread_authentication_only = true
  }
}

resource "azurerm_mssql_database" "main" {
  name                 = "escuela"
  server_id            = azurerm_mssql_server.main.id
  sku_name             = "Basic"
  storage_account_type = "Local"
  tags                 = local.tags

  short_term_retention_policy {
    retention_days = 7
  }
}

resource "azurerm_key_vault" "main" {
  name                          = "kv-${local.name}"
  resource_group_name           = azurerm_resource_group.main.name
  location                      = azurerm_resource_group.main.location
  tenant_id                     = data.azurerm_client_config.current.tenant_id
  sku_name                      = "standard"
  rbac_authorization_enabled    = true
  public_network_access_enabled = false
  soft_delete_retention_days    = 7
  tags                          = local.tags
}

# Encrypts the national IDs. Ephemeral + write-only: the value never reaches the Terraform state.
ephemeral "random_password" "cedula_key" {
  length  = 32
  special = false
}

# azapi creates the secret through the management API, because the vault is closed to the internet.
# Raising sensitive_body_version replaces the key, and existing IDs can no longer be decrypted.
resource "azapi_resource" "cedula_key" {
  type      = "Microsoft.KeyVault/vaults/secrets@2023-07-01"
  name      = "cedula-key"
  parent_id = azurerm_key_vault.main.id

  body = {
    properties = {
      contentType = "AES-256 key, base64"
    }
  }

  sensitive_body = {
    properties = {
      value = base64encode(ephemeral.random_password.cedula_key.result)
    }
  }
  sensitive_body_version = {
    "properties.value" = "1"
  }
}
