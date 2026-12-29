import java.nio.file.*;
import java.util.zip.*;
import java.io.*;
import java.lang.classfile.ClassFile;
import java.lang.classfile.Instruction;
import java.lang.classfile.instruction.ConstantInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.util.Set;

class ArchiveCheck {
    static void checkSettingsInput(Path file, String screen) throws Exception {
        String path = "com/soarclient/gui/settings/" + screen + ".class";
        try (var zip = new ZipFile(file.toFile())) {
            var entry = zip.getEntry(path);
            if (entry == null) throw new IOException("Missing " + screen);
            try (var input = zip.getInputStream(entry)) {
                var model = ClassFile.of().parse(input.readAllBytes());
                int checked = 0;
                for (var method : model.methods()) {
                    if (!Set.of("mouseClicked", "mouseDragged", "mouseReleased").contains(method.methodName().stringValue())) continue;
                    boolean buttonResult = false;
                    for (var element : method.code().orElseThrow()) {
                        if (!(element instanceof Instruction)) continue;
                        if (buttonResult) {
                            // InputConstants.MOUSE_BUTTON_LEFT is inlined by javac:
                            // SDL uses 1 for left click, unlike GLFW's 0.
                            if (!(element instanceof ConstantInstruction constant) || !Integer.valueOf(1).equals(constant.constantValue()))
                                throw new IOException("Settings uses the wrong native mouse button: " + method.methodName().stringValue());
                            checked++;
                            break;
                        }
                        if (element instanceof InvokeInstruction invoke && invoke.name().equalsString("button")) buttonResult = true;
                    }
                }
                if (checked != 3) throw new IOException("Missing SDL click/drag/release checks");
            }
        }
        System.out.println("Verified packaged " + screen + " click/drag/release use SDL left button 1");
    }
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
        checkSettingsInput(Path.of(args[0]), "MinecraftSettingsScreen");
        checkSettingsInput(Path.of(args[0]), "ColorPickerScreen");
        System.out.println("Verified Java ZipFile headers and CRCs: " + count + " nested jars");
    }
}
