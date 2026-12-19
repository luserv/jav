# The app uses this identity for SQL, Key Vault and the registry. No passwords.
resource "azurerm_user_assigned_identity" "app" {
  name                = "id-${local.name}"
  resource_group_name = azurerm_resource_group.main.name
  location            = azurerm_resource_group.main.location
  tags                = local.tags
}

resource "azurerm_role_assignment" "acr_pull" {
  scope                = azurerm_container_registry.main.id
  role_definition_name = "AcrPull"
  principal_id         = azurerm_user_assigned_identity.app.principal_id
}

resource "azurerm_role_assignment" "vault_read" {
  scope                = azurerm_key_vault.main.id
  role_definition_name = "Key Vault Secrets User"
  principal_id         = azurerm_user_assigned_identity.app.principal_id
}

resource "random_uuid" "scope" {}

resource "random_uuid" "role" {
  for_each = toset(["FUNCIONARIO", "ADMIN"])
}

# Entra ID app that users request a token for.
resource "azuread_application" "api" {
  display_name     = "api-${local.name}"
  sign_in_audience = "AzureADMyOrg"

  single_page_application {
    redirect_uris = ["https://app-${local.name}.azurewebsites.net/"]
  }

  app_role {
    id                   = random_uuid.role["FUNCIONARIO"].result
    value                = "FUNCIONARIO"
    display_name         = "Funcionario"
    description          = "Revisa trámites y cambia su estado."
    allowed_member_types = ["User"]
  }

  app_role {
    id                   = random_uuid.role["ADMIN"].result
    value                = "ADMIN"
    display_name         = "Administrador"
    description          = "Además, reabre trámites ya decididos."
    allowed_member_types = ["User"]
  }

  api {
    requested_access_token_version = 2

    oauth2_permission_scope {
      id                         = random_uuid.scope.result
      value                      = "access_as_user"
      type                       = "User"
      admin_consent_display_name = "Access the trámites API"
      admin_consent_description  = "Lets the app call the trámites API as the signed-in user."
    }
  }
}

resource "azuread_service_principal" "api" {
  client_id = azuread_application.api.client_id
}

# Whoever deploys starts as admin. Assign other staff in Entra ID.
resource "azuread_app_role_assignment" "admin" {
  app_role_id         = random_uuid.role["ADMIN"].result
  principal_object_id = data.azurerm_client_config.current.object_id
  resource_object_id  = azuread_service_principal.api.object_id
}

# Lets Azure CLI request a token without a consent screen.
resource "azuread_application_pre_authorized" "azure_cli" {
  application_id       = azuread_application.api.id
  authorized_client_id = "04b07795-8ddb-461a-bbee-02f9e1bf7b46"
  permission_ids       = [random_uuid.scope.result]
}
