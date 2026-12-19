variable "subscription_id" {
  type = string
}

variable "location" {
  type    = string
  default = "eastus2"
}

variable "image_tag" {
  description = "Only for the first apply. After that, the pipeline chooses the image."
  type        = string
  default     = "v2"
}

variable "budget_email" {
  description = "Receives the cost alerts."
  type        = string
}

variable "budget_amount" {
  description = "Monthly budget, in the billing currency of the subscription."
  type        = number
  default     = 20
}

variable "github_repo" {
  description = "Repository whose main branch may deploy. GitHub adds its numeric ids: gh api repos/OWNER/NAME/actions/oidc/customization/sub"
  type        = string
  default     = "luserv@96535551/jav@747082478"
}
