package tn.stadna.project.entities;

public enum QueueStatus {
    WAITING,     // User is waiting in queue
    PROMOTED,    // Queue entry promoted to active booking
    CANCELLED,    // User cancelled their queue entry
    EXPIRED       // Queue entry expired (time passed or other conditions)
}
