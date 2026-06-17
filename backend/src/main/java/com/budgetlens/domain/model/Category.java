package com.budgetlens.domain.model;

import java.util.UUID;

public class Category {

    private UUID id;
    private String name;
    private String icon;
    private String color;
    private boolean isSystem;
    private UUID userId; // null para categorias do sistema

    public Category() {}

    public Category(UUID id, String name, String icon, String color, boolean isSystem, UUID userId) {
        this.id = id;
        this.name = name;
        this.icon = icon;
        this.color = color;
        this.isSystem = isSystem;
        this.userId = userId;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public boolean isSystem() { return isSystem; }
    public void setSystem(boolean system) { isSystem = system; }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
}
