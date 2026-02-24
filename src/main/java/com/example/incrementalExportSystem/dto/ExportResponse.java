package com.example.incrementalExportSystem.dto;

public class ExportResponse {
    private String jobId;
    private String status;
    private String exportType;
    private String outputFilename;

    public ExportResponse(String jobId, String status, String exportType, String outputFilename) {
        this.jobId = jobId;
        this.status = status;
        this.exportType = exportType;
        this.outputFilename = outputFilename;
    }

    public String getJobId() {
        return jobId;
    }

    public void setJobId(String jobId) {
        this.jobId = jobId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getExportType() {
        return exportType;
    }

    public void setExportType(String exportType) {
        this.exportType = exportType;
    }

    public String getOutputFilename() {
        return outputFilename;
    }

    public void setOutputFilename(String outputFilename) {
        this.outputFilename = outputFilename;
    }

    @Override
    public String toString() {
        return "ExportResponse [jobId=" + jobId + ", status=" + status + ", exportType=" + exportType
                + ", outputFilename=" + outputFilename + "]";
    }


}
