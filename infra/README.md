# Trámites ciudadanos en Azure

`api/` es la aplicación: Spring Boot y, en `api/web/`, la interfaz en Svelte. `infra/` crea todo lo que necesita en Azure.

Requisitos: Terraform, Azure CLI y Docker.

## Desplegar

Crea `infra/terraform.tfvars`. Git lo ignora:

```hcl
subscription_id = "..."
budget_email    = "..."
# location      = "canadaeast"
```

Las cuentas nuevas suelen tener cuota 0 de App Service B1 o Azure SQL restringido en algunas regiones.
Si `apply` falla por eso, cambia `location`. La primera versión se desplegó en `canadaeast`.

En una suscripción nueva, registra antes los servicios:

```bash
for p in Web Sql KeyVault ContainerRegistry Network ManagedIdentity Insights OperationalInsights AlertsManagement; do az provider register -n Microsoft.$p --wait; done
```

Desde `infra/`:

```bash
az login
terraform init
terraform apply

REG=$(terraform output -raw registry)
az acr login -n $REG
docker build --platform linux/amd64 -t $REG.azurecr.io/api:v2 ../api
docker push $REG.azurecr.io/api:v2
az webapp restart -g $(terraform output -raw resource_group) -n $(terraform output -raw app_name)
```

La app falla hasta que la imagen está en el registro. Es normal en el primer `apply`.

### Conectar GitHub Actions

Después del primer `apply`, guarda en el repositorio los datos que usa el pipeline. No son contraseñas: se guardan como secretos para que no aparezcan en los logs públicos.

```bash
gh secret set AZURE_CLIENT_ID --body "$(terraform output -raw deploy_client_id)"
gh secret set AZURE_TENANT_ID --body "$(az account show --query tenantId -o tsv)"
gh secret set AZURE_SUBSCRIPTION_ID --body "$(az account show --query id -o tsv)"
gh variable set ACR_NAME --body "$(terraform output -raw registry)"
gh variable set APP_NAME --body "$(terraform output -raw app_name)"
gh variable set RESOURCE_GROUP --body "$(terraform output -raw resource_group)"
```

Desde ahí, cada push a `main` publica la versión nueva. Los cambios de infraestructura se aplican a mano con `terraform apply`.

Quien ejecuta `apply` queda como administrador de la aplicación. El [manual](../docs/manual.md#para-administradores) explica cómo dar acceso a otras personas.

## Probar

Abre la dirección de `terraform output app_url`. Para llamar a la API como funcionario:

```bash
TOKEN=$(az account get-access-token --scope "$(terraform output -raw api_client_id)/.default" --query accessToken -o tsv)
curl -H "Authorization: Bearer $TOKEN" $(terraform output -raw app_url)/api/tramites
```

Azure CLI guarda el token cerca de una hora. Un rol recién asignado puede dar 403 hasta que se renueve.

## Borrar todo

Esto elimina también la base de datos y la clave que cifra las cédulas.

```bash
terraform destroy
```

App Service B1, Azure SQL Basic, el registro y los endpoints privados se cobran mientras existen.
La alerta de presupuesto avisa por correo, pero no detiene el gasto.
