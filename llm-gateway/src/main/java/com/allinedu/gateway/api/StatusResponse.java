package com.allinedu.gateway.api;

import java.util.List;

public record StatusResponse(boolean available, String provider, List<String> models) {
}
