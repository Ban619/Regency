public final class CoordinationTask {
    private final String title;
    private final String owner;
    private final String due;
    private String status;

    public CoordinationTask(String title, String owner, String due, String status) {
        this.title = title;
        this.owner = owner;
        this.due = due;
        this.status = status;
    }

    public String title() {
        return title;
    }

    public String owner() {
        return owner;
    }

    public String due() {
        return due;
    }

    public String status() {
        return status;
    }

    public void markComplete() {
        status = "COMPLETE";
    }

    public boolean isComplete() {
        return status.equals("COMPLETE");
    }
}


