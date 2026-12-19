# Key Vault, ACR and SQL Server names are global across Azure.
resource "random_string" "suffix" {
  length  = 6
  upper   = false
  special = false
}

locals {
  name = "escuela-${random_string.suffix.result}"
  tags = {
    project = "escuela"
    managed = "terraform"
  }
}

resource "azurerm_resource_group" "main" {
  name     = "rg-${local.name}"
  location = var.location
  tags     = local.tags
}

resource "azurerm_consumption_budget_resource_group" "main" {
  name              = "budget-${local.name}"
  resource_group_id = azurerm_resource_group.main.id
  amount            = var.budget_amount
  time_grain        = "Monthly"

  time_period {
    start_date = formatdate("YYYY-MM-01'T'00:00:00Z", plantimestamp())
  }

  dynamic "notification" {
    for_each = [50, 90]
    content {
      operator       = "GreaterThan"
      threshold      = notification.value
      contact_emails = [var.budget_email]
    }
  }

  lifecycle {
    ignore_changes = [time_period]
  }
}
