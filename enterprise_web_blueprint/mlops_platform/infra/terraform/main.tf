# Stage 32: Terraform IaC for AWS S3 (SSE-KMS), ECR, ECS Fargate & IAM
terraform {
  required_version = ">= 1.6.0"
}

provider "aws" {
  region = var.aws_region
}

variable "aws_region" { default = "ap-south-1" }
variable "env" { default = "prod" }

resource "aws_s3_bucket" "data_lake" {
  bucket = "auditguard-${var.env}-datalake"
}

resource "aws_s3_bucket_server_side_encryption_configuration" "sse" {
  bucket = aws_s3_bucket.data_lake.id
  rule {
    apply_server_side_encryption_by_default {
      sse_algorithm = "aws:kms"
    }
  }
}

resource "aws_ecr_repository" "api_repo" {
  name                 = "auditguard-api-${var.env}"
  image_tag_mutability = "IMMUTABLE"
}

resource "aws_ecs_cluster" "cluster" {
  name = "auditguard-ecs-${var.env}"
}
