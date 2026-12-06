package com.lemon.npc.model;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.ItemDisplay;

import java.util.ArrayList;
import java.util.List;

public class OrbitRingData {
    private final String ringName;
    private String attachedNpcName;
    private Location fixedLocation;
    private double heightOffset = 0.85;
    private double heightDrop = 0.25;

    private Material orbitItem = Material.DIAMOND;
    private int rows = 2;
    private int itemsPerRow = 4;
    private float itemScale = 0.5f;
    private double orbitRadius = 1.35;
    private double orbitSpeed = 0.24;
    private double waveAmplitude = 0.38;
    private double waveSpeed = 0.28;
    private double currentAngle = 0.0;
    private double wavePhase = 0.0;
    private final List<ItemDisplay> displays = new ArrayList<>();

    // Vindicator ground-impact smoke effect state
    private boolean vindicatorEffectEnabled = true;
    private int effectTickCounter = 0;

    public OrbitRingData(String ringName, Location fixedLocation, double defaultSpeed, float defaultScale, double defaultDrop, boolean defaultVindicatorEffect) {
        this.ringName = ringName;
        this.fixedLocation = fixedLocation != null ? fixedLocation.clone() : null;
        this.orbitSpeed = defaultSpeed;
        this.itemScale = defaultScale;
        this.heightDrop = defaultDrop;
        this.vindicatorEffectEnabled = defaultVindicatorEffect;
    }

    public String getRingName() {
        return ringName;
    }

    public String getAttachedNpcName() {
        return attachedNpcName;
    }

    public void setAttachedNpcName(String attachedNpcName) {
        this.attachedNpcName = attachedNpcName;
    }

    public Location getFixedLocation() {
        return fixedLocation;
    }

    public void setFixedLocation(Location fixedLocation) {
        this.fixedLocation = fixedLocation != null ? fixedLocation.clone() : null;
    }

    public double getHeightOffset() {
        return heightOffset;
    }

    public void setHeightOffset(double heightOffset) {
        this.heightOffset = heightOffset;
    }

    public double getHeightDrop() {
        return heightDrop;
    }

    public void setHeightDrop(double heightDrop) {
        this.heightDrop = heightDrop;
    }

    public Material getOrbitItem() {
        return orbitItem;
    }

    public void setOrbitItem(Material orbitItem) {
        this.orbitItem = orbitItem;
    }

    public int getRows() {
        return rows;
    }

    public void setRows(int rows) {
        this.rows = Math.max(1, rows);
    }

    public int getItemsPerRow() {
        return itemsPerRow;
    }

    public void setItemsPerRow(int itemsPerRow) {
        this.itemsPerRow = Math.max(1, itemsPerRow);
    }

    public float getItemScale() {
        return itemScale;
    }

    public void setItemScale(float itemScale) {
        this.itemScale = Math.max(0.05f, itemScale);
    }

    public double getOrbitRadius() {
        return orbitRadius;
    }

    public void setOrbitRadius(double orbitRadius) {
        this.orbitRadius = orbitRadius;
    }

    public double getOrbitSpeed() {
        return orbitSpeed;
    }

    public void setOrbitSpeed(double orbitSpeed) {
        this.orbitSpeed = orbitSpeed;
    }

    public double getWaveAmplitude() {
        return waveAmplitude;
    }

    public void setWaveAmplitude(double waveAmplitude) {
        this.waveAmplitude = waveAmplitude;
    }

    public double getWaveSpeed() {
        return waveSpeed;
    }

    public void setWaveSpeed(double waveSpeed) {
        this.waveSpeed = waveSpeed;
    }

    public double getCurrentAngle() {
        return currentAngle;
    }

    public void setCurrentAngle(double currentAngle) {
        this.currentAngle = currentAngle;
    }

    public double getWavePhase() {
        return wavePhase;
    }

    public void setWavePhase(double wavePhase) {
        this.wavePhase = wavePhase;
    }

    public List<ItemDisplay> getDisplays() {
        return displays;
    }

    public boolean isVindicatorEffectEnabled() {
        return vindicatorEffectEnabled;
    }

    public void setVindicatorEffectEnabled(boolean vindicatorEffectEnabled) {
        this.vindicatorEffectEnabled = vindicatorEffectEnabled;
    }

    public int getEffectTickCounter() {
        return effectTickCounter;
    }

    public void setEffectTickCounter(int effectTickCounter) {
        this.effectTickCounter = effectTickCounter;
    }
}
