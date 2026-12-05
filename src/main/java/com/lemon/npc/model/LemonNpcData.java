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

    // Orbiting item settings
    private Material orbitItem = Material.DIAMOND;
    private int orbitCount = 3;
    private double orbitRadius = 1.5;
    private double orbitSpeed = 0.08;
    private double currentAngle = 0.0;
    private final List<ItemDisplay> orbitDisplays = new ArrayList<>();

    // Animation state: NONE, SIT, RIDE_WOLF, RUN_PATROL
    private String animation = "NONE";
    private Entity mountEntity;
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

    public Material getOrbitItem() {
        return orbitItem;
    }

    public void setOrbitItem(Material orbitItem) {
        this.orbitItem = orbitItem;
    }

    public int getOrbitCount() {
        return orbitCount;
    }

    public void setOrbitCount(int orbitCount) {
        this.orbitCount = Math.max(1, orbitCount);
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

    public double getCurrentAngle() {
        return currentAngle;
    }

    public void setCurrentAngle(double currentAngle) {
        this.currentAngle = currentAngle;
    }

    public List<ItemDisplay> getOrbitDisplays() {
        return orbitDisplays;
    }

    public String getAnimation() {
        return animation;
    }

    public void setAnimation(String animation) {
        this.animation = animation;
    }

    public Entity getMountEntity() {
        return mountEntity;
    }

    public void setMountEntity(Entity mountEntity) {
        this.mountEntity = mountEntity;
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
