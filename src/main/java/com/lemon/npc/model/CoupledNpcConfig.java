package com.lemon.npc.model;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.ItemDisplay;

import java.util.ArrayList;
import java.util.List;

public class CoupledNpcConfig {
    private final String fancyNpcName;
    private Location lastKnownLocation;

    // Action command / text triggered when interacting with the FancyNpcs NPC via LemonNPC
    private String actionCommand = "";

    // Fast dual-row wave orbiting items (2 rows x 4 items per row, half-block scale = 0.5)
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
    private final List<ItemDisplay> orbitDisplays = new ArrayList<>();

    public CoupledNpcConfig(String fancyNpcName, Location initialLocation) {
        this.fancyNpcName = fancyNpcName;
        this.lastKnownLocation = initialLocation != null ? initialLocation.clone() : null;
    }

    public String getFancyNpcName() {
        return fancyNpcName;
    }

    public Location getLastKnownLocation() {
        return lastKnownLocation;
    }

    public void setLastKnownLocation(Location lastKnownLocation) {
        this.lastKnownLocation = lastKnownLocation != null ? lastKnownLocation.clone() : null;
    }

    public String getActionCommand() {
        return actionCommand;
    }

    public void setActionCommand(String actionCommand) {
        this.actionCommand = actionCommand != null ? actionCommand : "";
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
        this.itemScale = itemScale;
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

    public List<ItemDisplay> getOrbitDisplays() {
        return orbitDisplays;
    }
}
