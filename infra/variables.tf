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
  description = "Repository whose main branch may deploy, as owner/name."
  type        = string
  default     = "luserv/jav"
}
