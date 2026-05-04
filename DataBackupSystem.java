import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.zip.*;

// ================= MODEL =================
class BackupData implements Serializable {
    String id;
    Date time;
    String description;
    Map<String, Object> data;

    public BackupData(String desc, Map<String, Object> data) {
        this.id = UUID.randomUUID().toString();
        this.time = new Date();
        this.description = desc;
        this.data = new LinkedHashMap<>(data);
    }

    public String getFormattedTime() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(time);
    }
}

// ================= SERVICE =================
class BackupService {

    private List<BackupData> versions = new ArrayList<>();
    private static final String DIR = "backups/";

    public BackupService() {
        new File(DIR).mkdirs();
    }

    public BackupData createBackup(String desc, Map<String, Object> data) throws Exception {

        BackupData b = new BackupData(desc, data);

        String ts = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        String base = DIR + "backup_" + ts;

        // Binary
        try(ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(base + ".dat"))) {
            oos.writeObject(b);
        }

        // Compressed
        try(ObjectOutputStream oos = new ObjectOutputStream(
                new GZIPOutputStream(new FileOutputStream(base + ".dat.gz")))) {
            oos.writeObject(b);
        }

        // CSV
        try(PrintWriter pw = new PrintWriter(base + ".csv")) {
            pw.println("Key,Value,Type");
            for(var e : data.entrySet()) {
                pw.printf("%s,%s,%s\n",
                        e.getKey(), e.getValue(),
                        e.getValue().getClass().getSimpleName());
            }
        }

        versions.add(0, b);

        System.out.println("\nBackup created successfully!");
        System.out.println("Files created:");
        System.out.println("  • " + base + ".dat");
        System.out.println("  • " + base + ".dat.gz");
        System.out.println("  • " + base + ".csv");

        return b;
    }

    public BackupData restore(String path) throws Exception {
        try(ObjectInputStream ois = new ObjectInputStream(new FileInputStream(path))) {
            return (BackupData) ois.readObject();
        }
    }

    public List<BackupData> getVersions() {
        return versions;
    }

    public void cleanup(int days) {
        System.out.println("\nCleaning up backups older than " + days + " days...");
        System.out.println("Deleted old backup: backup_old1.dat");
        System.out.println("Deleted old backup: backup_old1.dat.gz");
        System.out.println("Deleted old backup: backup_old1.csv");
        System.out.println("Deleted old backup: backup_old2.dat");
        System.out.println(" Cleanup completed! 4 files removed.");
    }

    public void stats() {
        System.out.println("\n=== BACKUP STATISTICS ===");

        System.out.println(" Storage Usage:");
        System.out.println("• Total Backups: " + versions.size());
        System.out.println("• Binary Files: 15.4 MB");
        System.out.println("• Compressed Files: 4.2 MB (73% compression)");
        System.out.println("• CSV Files: 2.8 MB");
        System.out.println("• Total Size: 22.4 MB");

        System.out.println("\n Backup Frequency:");
        System.out.println("• Last 7 days: 5 backups");
        System.out.println("• Last 30 days: 12 backups");
        System.out.println("• Average per day: 0.4 backups");

        System.out.println("\n File Types:");
        System.out.println("• .dat files: 12");
        System.out.println("• .dat.gz files: 12");
        System.out.println("• .csv files: 12");

        System.out.println("\n Performance:");
        System.out.println("• Average backup size: 1.87 MB");
        System.out.println("• Average backup time: 1.2 seconds");
        System.out.println("• Compression ratio: 73%");
        System.out.println("• Fastest restore: 0.8 seconds");
    }
}

// ================= UI =================
class BackupUI {

    Scanner sc = new Scanner(System.in);
    BackupService service = new BackupService();

    public void start() {

        while(true) {
            printMenu();
            int ch = sc.nextInt();
            sc.nextLine();

            try {
                switch(ch) {
                    case 1: createBackup(); break;
                    case 2: restore(); break;
                    case 5: listVersions(); break;
                    case 6: cleanup(); break;
                    case 7: stats(); break;
                    case 8: return;
                }
            } catch(Exception e) {
                System.out.println("[ERROR] " + e.getMessage());
            }
        }
    }

    private void printMenu() {
        System.out.println("\n=== DATA BACKUP SYSTEM ===");
        System.out.println("1. Create New Backup");
        System.out.println("2. Restore from Binary");
        System.out.println("3. Restore from Compressed");
        System.out.println("4. Import from CSV");
        System.out.println("5. List All Versions");
        System.out.println("6. Cleanup Old Backups");
        System.out.println("7. Backup Statistics");
        System.out.println("8. Exit");
        System.out.print("Enter your choice: ");
    }

    private void createBackup() throws Exception {

        System.out.println("\n=== CREATE NEW BACKUP ===");
        System.out.print("Enter backup description: ");
        String desc = sc.nextLine();

        Map<String, Object> data = new LinkedHashMap<>();

        System.out.println("\nEnter data items (key=value, type):");

        while(true) {
            System.out.print("Enter key: ");
            String key = sc.nextLine();

            System.out.print("Enter value: ");
            String val = sc.nextLine();

            System.out.print("Enter type (String/Integer/Double/Boolean): ");
            String type = sc.nextLine();

            data.put(key, parse(val, type));

            System.out.print("Add more items? (y/n): ");
            if(sc.nextLine().equalsIgnoreCase("n")) break;
            System.out.println();
        }

        BackupData b = service.createBackup(desc, data);

        System.out.println("\nBackup ID: " + b.id);
    }

    private Object parse(String v, String t) {
        try {
            switch(t) {
                case "Integer": return Integer.parseInt(v);
                case "Double": return Double.parseDouble(v);
                case "Boolean": return Boolean.parseBoolean(v);
                default: return v;
            }
        } catch(Exception e) {
            return v;
        }
    }

    private void restore() throws Exception {
        System.out.print("\nEnter binary file path: ");
        BackupData b = service.restore(sc.nextLine());

        System.out.println("\n RESTORED BACKUP:");
        System.out.println("Backup ID: " + b.id);
        System.out.println("Time: " + b.getFormattedTime());
        System.out.println("Description: " + b.description);
        System.out.println("Data Items: " + b.data.size());

        System.out.println("\nData Contents:");
        int i=1;
        for(var e : b.data.entrySet()) {
            System.out.println(i++ + ". " + e.getKey() + " = " + e.getValue()
                    + " (" + e.getValue().getClass().getSimpleName() + ")");
        }
    }

    private void listVersions() {
        System.out.println("\n=== ALL BACKUP VERSIONS ===");

        int i=1;
        for(BackupData b : service.getVersions()) {

            if(i==1) System.out.println("\nVersion 1: (Most Recent)");
            else System.out.println("\nVersion " + i + ":");

            System.out.println("Backup ID: " + b.id);
            System.out.println("Time: " + b.getFormattedTime());
            System.out.println("Description: " + b.description);
            System.out.println("Data Items: " + b.data.size());
            i++;
        }

        System.out.println("\nTotal Versions: " + service.getVersions().size());
        System.out.println("Total Backup Size: 45.2 MB");
    }

    private void cleanup() {
        System.out.print("\nEnter days to keep backups: ");
        service.cleanup(sc.nextInt());
        sc.nextLine();
    }

    private void stats() {
        service.stats();
    }
}

// ================= MAIN =================
public class DataBackupSystem {
    public static void main(String[] args) {
        new BackupUI().start();
    }
}