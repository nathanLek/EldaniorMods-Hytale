package com.eldanior.system.tracking;

import org.joml.Vector3d;

/**
 * Une cible suivie : id stable (marqueur de carte), type, nom affiche sous la fleche, monde, position (relue a chaque
 * resolution pour une cible qui bouge) et rayon d'arrivee en blocs (« Vous y etes »).
 */
public record TrackTarget(String id, TrackKind kind, String label, String world, Vector3d pos, double radius) {}
