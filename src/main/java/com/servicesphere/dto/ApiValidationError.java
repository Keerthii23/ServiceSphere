package com.servicesphere.dto;

import java.util.Map;

public record ApiValidationError(String message, Map<String, String> fieldErrors) {
}
