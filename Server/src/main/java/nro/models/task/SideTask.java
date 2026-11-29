package nro.models.task;

import nro.consts.ConstTask;

/**
 *
 * @author 💖 YTB ThanhBN 💖
 * 
 *
 */
public class SideTask {

    public SideTaskTemplate template;

    public int count;

    public int maxCount;

    public int level;

    public int leftTask;

    public long receivedTime;

    public boolean notify0;
    public boolean notify10;
    public boolean notify20;
    public boolean notify30;
    public boolean notify40;
    public boolean notify50;
    public boolean notify60;
    public boolean notify70;
    public boolean notify80;
    public boolean notify90;

    public void reset() {
        this.template = null;
        this.count = 0;
        this.level = 0;
        this.maxCount = 0;
        this.notify0 = false;
        this.notify10 = false;
        this.notify20 = false;
        this.notify30 = false;
        this.notify40 = false;
        this.notify50 = false;
        this.notify60 = false;
        this.notify70 = false;
        this.notify80 = false;
        this.notify90 = false;
    }

    public SideTask() {
        this.leftTask = ConstTask.MAX_SIDE_TASK;
    }

    public boolean isDone() {
        return this.template != null && this.maxCount > 0 && this.count >= this.maxCount;
    }

    public void refreshDay(long now) {
        if (receivedTime <= 0) { receivedTime = now; return; }
        var timezone = java.time.ZoneId.systemDefault();
        var today = java.time.Instant.ofEpochMilli(now).atZone(timezone).toLocalDate();
        if (java.time.Instant.ofEpochMilli(receivedTime).atZone(timezone).toLocalDate().isBefore(today)) {
            reset(); leftTask = ConstTask.MAX_SIDE_TASK; receivedTime = now;
        }
    }

    public String getName() {
        if (this.template != null) {
            return this.template.name.replaceAll("%1", String.valueOf(maxCount));
        }
        return "Hiện tại không có nhiệm vụ nào";
    }

    public String getLevel() {
        switch (this.level) {
            case ConstTask.EASY:
                return "Dễ";
            case ConstTask.NORMAL:
                return "Bình thường";
            case ConstTask.HARD:
                return "Khó";
            case ConstTask.VERY_HARD:
                return "Siêu khó";
            case ConstTask.HELL:
                return "Địa ngục";
            default:
                return "";
        }
    }

    public int getPercentProcess() {
        if (template == null || maxCount <= 0) return 0;
        if (this.count >= this.maxCount) {
            return 100;
        }
        return (int) ((long) Math.max(0, count) * 100 / maxCount);
    }
}
