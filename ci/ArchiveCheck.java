import java.nio.file.*;
import java.util.zip.*;
import java.io.*;
import java.lang.classfile.ClassFile;
import java.util.Set;

class ArchiveCheck {
    static void checkLivingEntityMixin(Path file) throws Exception {
        String name = "com/soarclient/mixin/mixins/minecraft/entity/MixinLivingEntity.class";
        try (var zip = new ZipFile(file.toFile())) {
            var entry = zip.getEntry(name);
            if (entry == null) throw new IOException("Missing " + name);
            try (var input = zip.getInputStream(entry)) {
                var model = ClassFile.of().parse(input.readAllBytes());
                var obsolete = Set.of("swingTime", "swinging", "swingingArm");
                for (var field : model.fields()) {
                    if (obsolete.contains(field.fieldName().stringValue()))
                        throw new IOException("Obsolete pre-26.3 LivingEntity field in built JAR: " + field.fieldName().stringValue());
                }
                if (model.fields().stream().noneMatch(field -> field.fieldName().equalsString("noJumpDelay")
                        && field.fieldType().equalsString("I")))
                    throw new IOException("Unexpected LivingEntity mixin in built JAR");
            }
        }
        System.out.println("Verified built LivingEntity mixin has no obsolete swing fields");
    }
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
        checkLivingEntityMixin(Path.of(args[0]));
        System.out.println("Verified Java ZipFile headers and CRCs: " + count + " nested jars");
    }
}
