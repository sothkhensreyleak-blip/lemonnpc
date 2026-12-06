package com.lemon.npc.model;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;

import java.util.ArrayList;
import java.util.List;

public class LemonNpcData {
    private final String id;
    private Location baseLocation;

    private Entity npcEntity;
    private String skinType = "STEVE";

    // Fast dual-row wave orbiting items (2 rows x 4 items per row, half-block scale = 0.5)
    private Material orbitItem = Material.DIAMOND;
    private int rows = 2;
    private int itemsPerRow = 4;
    private float itemScale = 0.5f;
    private double orbitRadius = 1.35;
    private double orbitSpeed = 0.22; // Fast rotation speed
    private double waveAmplitude = 0.35;
    private double waveSpeed = 0.25;  // Fast wave up/down speed
    private double currentAngle = 0.0;
    private double wavePhase = 0.0;
    private final List<ItemDisplay> orbitDisplays = new ArrayList<>();

    // Coupled FancyHolograms name
    private String linkedHologram;

    // Animation state: NONE, RUN_PATROL, SIT
    private String animation = "NONE";
    private Entity seatEntity;
    private final List<Location> patrolPoints = new ArrayList<>();
    private int currentPatrolIndex = 0;

    public LemonNpcData(String id, Location baseLocation) {
        this.id = id;
        this.baseLocation = baseLocation.clone();
    }

    public String getId() {
        return id;
    }

    public Location getBaseLocation() {
        return baseLocation;
    }

    public void setBaseLocation(Location baseLocation) {
        this.baseLocation = baseLocation.clone();
    }

    public Entity getNpcEntity() {
        return npcEntity;
    }

    public void setNpcEntity(Entity npcEntity) {
        this.npcEntity = npcEntity;
    }

    public String getSkinType() {
        return skinType;
    }

    public void setSkinType(String skinType) {
        this.skinType = skinType.toUpperCase();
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

    public String getLinkedHologram() {
        return linkedHologram;
    }

    public void setLinkedHologram(String linkedHologram) {
        this.linkedHologram = linkedHologram;
    }

    public String getAnimation() {
        return animation;
    }

    public void setAnimation(String animation) {
        this.animation = animation;
    }

    public Entity getSeatEntity() {
        return seatEntity;
    }

    public void setSeatEntity(Entity seatEntity) {
        this.seatEntity = seatEntity;
    }

    public List<Location> getPatrolPoints() {
        return patrolPoints;
    }

    public int getCurrentPatrolIndex() {
        return currentPatrolIndex;
    }

    public void setCurrentPatrolIndex(int currentPatrolIndex) {
        this.currentPatrolIndex = currentPatrolIndex;
    }
}
