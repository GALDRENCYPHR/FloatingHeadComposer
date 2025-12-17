package app.video;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class JobQueue {
    private final BlockingQueue<ExportJob> queue = new LinkedBlockingQueue<>();
    private final ObservableList<ExportJob> allJobs = FXCollections.observableArrayList();
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final FfmpegRunner ffmpegRunner = new FfmpegRunner();
    private volatile ExportJob activeJob = null;
    private volatile Thread workerThread = null;

    public ObservableList<ExportJob> getAllJobs() {
        return allJobs;
    }

    public void enqueue(ExportJob job) {
        queue.offer(job);
        Platform.runLater(() -> allJobs.add(job));
    }

    public void start() {
        if (running.compareAndSet(false, true)) {
            workerThread = new Thread(this::processQueue, "export-queue-worker");
            workerThread.setDaemon(true);
            workerThread.start();
        }
    }

    public void stop() {
        running.set(false);
        if (workerThread != null) {
            workerThread.interrupt();
        }
    }

    public void cancelActive() {
        if (activeJob != null && activeJob.getStatus() == ExportJob.JobStatus.RUNNING) {
            activeJob.setStatus(ExportJob.JobStatus.CANCELLED);
            activeJob.setErrorMessage("Cancelled by user");
            updateJobInList(activeJob);
            if (workerThread != null) {
                workerThread.interrupt();
            }
        }
    }

    public void clearCompleted() {
        Platform.runLater(() -> allJobs.removeIf(job -> 
            job.getStatus() == ExportJob.JobStatus.COMPLETED || 
            job.getStatus() == ExportJob.JobStatus.FAILED ||
            job.getStatus() == ExportJob.JobStatus.CANCELLED
        ));
    }

    private void processQueue() {
        while (running.get()) {
            try {
                ExportJob job = queue.take();
                activeJob = job;
                
                job.setStatus(ExportJob.JobStatus.RUNNING);
                updateJobInList(job);

                try {
                    ffmpegRunner.runWithCallbacks(job.getSettings(), progress -> {
                        Platform.runLater(() -> {
                            job.setProgress(progress);
                            updateJobInList(job);
                        });
                    }, null);

                    job.setStatus(ExportJob.JobStatus.COMPLETED);
                    job.setProgress(1.0);
                } catch (InterruptedException e) {
                    if (job.getStatus() != ExportJob.JobStatus.CANCELLED) {
                        job.setStatus(ExportJob.JobStatus.FAILED);
                        job.setErrorMessage("Interrupted");
                    }
                } catch (java.io.IOException | RuntimeException e) {
                    job.setStatus(ExportJob.JobStatus.FAILED);
                    job.setErrorMessage(e.getMessage() != null ? e.getMessage() : "Unknown error");
                }

                updateJobInList(job);
                activeJob = null;

            } catch (InterruptedException e) {
                if (!running.get()) {
                    break;
                }
            }
        }
    }

    private void updateJobInList(ExportJob job) {
        Platform.runLater(() -> {
            int index = allJobs.indexOf(job);
            if (index >= 0) {
                allJobs.set(index, job);
            }
        });
    }

    public ExportJob getActiveJob() {
        return activeJob;
    }

    public boolean isRunning() {
        return running.get();
    }
}
