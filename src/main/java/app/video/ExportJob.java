package app.video;

import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;

public class ExportJob {
    public enum JobStatus {
        PENDING,
        RUNNING,
        COMPLETED,
        FAILED,
        CANCELLED
    }

    private final String id;
    private final OverlaySettings settings;
    private final Instant createdAt;
    private JobStatus status;
    private double progress;
    private String errorMessage;

    public ExportJob(OverlaySettings settings) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.settings = settings;
        this.createdAt = Instant.now();
        this.status = JobStatus.PENDING;
        this.progress = 0.0;
    }

    public String getId() {
        return id;
    }

    public OverlaySettings getSettings() {
        return settings;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public JobStatus getStatus() {
        return status;
    }

    public void setStatus(JobStatus status) {
        this.status = status;
    }

    public double getProgress() {
        return progress;
    }

    public void setProgress(double progress) {
        this.progress = progress;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getOutputName() {
        Path outputPath = settings.getOutputPath();
        return outputPath != null ? outputPath.getFileName().toString() : "unknown";
    }
}
