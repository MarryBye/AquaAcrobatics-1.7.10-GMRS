package com.marrybye.oceansandcaves.entity;

public class EntitySize {

    public final float width;
    public final float height;

    public EntitySize(float widthIn, float heightIn) {
        this.width = widthIn;
        this.height = heightIn;
    }

    public static EntitySize flexible(float widthIn, float heightIn) {
        return new EntitySize(widthIn, heightIn);
    }
}
