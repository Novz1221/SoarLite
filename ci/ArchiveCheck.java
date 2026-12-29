import java.nio.file.*;
import java.util.zip.*;
import java.io.*;

class ArchiveCheck {
    static int check(Path file) throws Exception {
        int count = 0;
        try (var zip = new ZipFile(file.toFile())) {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                if (entry.isDirectory()) continue;
                try (var input = new CheckedInputStream(zip.getInputStream(entry), new CRC32())) {
                    if (entry.getName().startsWith("META-INF/jars/") && entry.getName().endsWith(".jar")) {
                        Path tmp = Files.createTempFile("nested-", ".jar");
                        try {
                            Files.copy(input, tmp, StandardCopyOption.REPLACE_EXISTING);
                            count += 1 + check(tmp);
                        } finally { Files.delete(tmp); }
                    } else input.transferTo(OutputStream.nullOutputStream());
                    if (input.getChecksum().getValue() != entry.getCrc()) throw new IOException(entry.getName());
                }
            }
        }
        return count;
    }
    public static void main(String[] args) throws Exception {
        int count = check(Path.of(args[0]));
        if (count < 17) throw new IOException("Missing bundled libraries");
        System.out.println("Verified Java ZipFile headers and CRCs: " + count + " nested jars");
    }
}
