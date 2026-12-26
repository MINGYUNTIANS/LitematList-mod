import static org.objectweb.asm.Opcodes.ACC_PUBLIC;
import static org.objectweb.asm.Opcodes.ACC_STATIC;
import static org.objectweb.asm.Opcodes.GETSTATIC;
import static org.objectweb.asm.Opcodes.H_GETSTATIC;
import static org.objectweb.asm.Opcodes.H_INVOKESTATIC;
import static org.objectweb.asm.Opcodes.H_PUTSTATIC;
import static org.objectweb.asm.Opcodes.INVOKESTATIC;
import static org.objectweb.asm.Opcodes.PUTSTATIC;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Handle;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.jar.JarFile;

/** Inspects the release bytecode without loading Minecraft, Fabric, or any mod. */
public final class CheckPlayerControl {
    private static final String ROOT = "com/litematlist/";
    private static final String SCREEN = ROOT + "gui/RawMaterialScreen";
    private static final String API = ROOT + "api/LitematListAPI";
    private final Map<String, ClassNode> providers = new HashMap<>();
    private final Set<String> members = new TreeSet<>();
    private final Set<String> failures = new TreeSet<>();

    public static void main(String[] args) throws IOException {
        for (int i = 0; i < args.length; i += 3) {
            CheckPlayerControl checker = new CheckPlayerControl();
            if (args[i + 1].equals("--independent")) checker.verifySelection(args[i + 2]);
            else checker.inspect(args[i + 1], args[i + 2]);
            System.out.println(
                    "RESULT "
                            + args[i]
                            + " "
                            + checker.members.size()
                            + " "
                            + checker.failures.size());
            checker.members.forEach(member -> System.out.println("  " + member));
            checker.failures.forEach(failure -> System.out.println("  ERROR " + failure));
        }
    }

    private void verifySelection(String provider) throws IOException {
        for (ClassNode node : read(provider, true)) providers.put(node.name, node);
        String screen = ROOT + "gui/MaterialListScreen";
        for (String method : List.of("getMaterialList", "isAvailable", "getMaterialListName")) {
            requireCall(API, method, screen, "getPlayerControlEntry");
        }
        String upload = ROOT + "material/upload/";
        requireCall(screen, "getPlayerControlEntry", upload + "UploadSelection", "find");
        requireCall(API, "snapshot", upload + "UploadedMaterials", "read");
        var list = providers.get(screen);
        if (list == null) return;
        boolean selected = false;
        for (MethodNode method : list.methods) {
            if (!method.name.equals("getPlayerControlEntry")) continue;
            for (var insn : method.instructions) {
                if (insn instanceof FieldInsnNode field
                        && field.getOpcode() == GETSTATIC
                        && field.owner.equals(ROOT + "gui/MaterialDataStore")
                        && field.name.equals("playerControlPlusUploaded")
                        && field.desc.equals("Ljava/lang/String;")) selected = true;
            }
        }
        members.add(screen + ".getPlayerControlEntry -> playerControlPlusUploaded");
        if (!selected) failures.add("No PlayerControl++ selection field read");
    }

    private void requireCall(String owner, String name, String callee, String target) {
        String edge = owner + "." + name + " -> " + callee + "." + target;
        members.add(edge);
        var node = providers.get(owner);
        boolean found = false;
        if (node != null)
            for (MethodNode method : node.methods) {
                if (!method.name.equals(name)) continue;
                for (var insn : method.instructions) {
                    if (!(insn instanceof MethodInsnNode call)) continue;
                    if (call.owner.equals(callee) && call.name.equals(target)) found = true;
                    if (call.owner.equals(ROOT + "gui/MaterialListScreen")
                            && call.name.equals("getUploadedEntry"))
                        failures.add("TweakerMore entry read in " + owner + "." + name);
                }
            }
        if (!found) failures.add("Absent " + edge);
    }

    private static List<ClassNode> read(String path, boolean provider) throws IOException {
        List<ClassNode> nodes = new ArrayList<>();
        try (JarFile jar = new JarFile(path)) {
            for (var file : Collections.list(jar.entries())) {
                if (!file.getName().endsWith(".class")) continue;
                if (provider && !file.getName().startsWith(ROOT)) continue;
                byte[] bytes;
                try (var stream = jar.getInputStream(file)) {
                    bytes = stream.readAllBytes();
                }
                if (!provider
                        && !new String(bytes, StandardCharsets.ISO_8859_1)
                                .replace('.', '/')
                                .contains(ROOT)) continue;
                ClassNode node = new ClassNode();
                new ClassReader(bytes)
                        .accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                nodes.add(node);
            }
        }
        return nodes;
    }

    private void inspect(String consumer, String provider) throws IOException {
        for (ClassNode node : read(provider, true)) providers.put(node.name, node);
        for (ClassNode node : read(consumer, false)) {
            if (node.name.endsWith("/RawMaterialScreenMixin")) checkMixin(node);
            for (MethodNode method : node.methods) {
                for (AbstractInsnNode insn : method.instructions) {
                    if (insn instanceof FieldInsnNode field) {
                        member(
                                field.owner,
                                field.name,
                                field.desc,
                                field.getOpcode() == GETSTATIC || field.getOpcode() == PUTSTATIC,
                                false);
                    } else if (insn instanceof MethodInsnNode call) {
                        member(
                                call.owner,
                                call.name,
                                call.desc,
                                call.getOpcode() == INVOKESTATIC,
                                false);
                    } else if (insn instanceof InvokeDynamicInsnNode dyn) {
                        checkHandle(dyn.bsm);
                        for (Object arg : dyn.bsmArgs)
                            if (arg instanceof Handle handle) checkHandle(handle);
                    } else if (insn instanceof LdcInsnNode ldc
                            && ldc.cst instanceof Handle handle) {
                        checkHandle(handle);
                    }
                }
            }
        }
        requireReference("static " + API + ".getMaterialList()Ljava/util/List;");
        requireReference("static " + API + ".isAvailable()Z");
        requireReference("mixin " + SCREEN + ".displayDepth:I");
        requireReference("mixin " + SCREEN + ".loadOrAnalyze()V");
    }

    private void requireReference(String signature) {
        if (!members.contains(signature)) failures.add("Missing consumer reference " + signature);
    }

    private void checkHandle(Handle handle) {
        int tag = handle.getTag();
        member(
                handle.getOwner(),
                handle.getName(),
                handle.getDesc(),
                tag == H_INVOKESTATIC || tag == H_GETSTATIC || tag == H_PUTSTATIC,
                false);
    }

    private static AnnotationNode annotation(List<AnnotationNode> annotations, String name) {
        if (annotations != null)
            for (var annotation : annotations) {
                if (annotation.desc.equals("Lorg/spongepowered/asm/mixin/" + name + ";"))
                    return annotation;
            }
        return null;
    }

    private static Object value(AnnotationNode annotation, String key) {
        if (annotation != null && annotation.values != null)
            for (int i = 0; i < annotation.values.size(); i += 2)
                if (key.equals(annotation.values.get(i))) return annotation.values.get(i + 1);
        return null;
    }

    private void checkMixin(ClassNode mixin) {
        var target = annotation(mixin.invisibleAnnotations, "Mixin");
        if (!(value(target, "targets") instanceof List<?> list)
                || list.stream().noneMatch(t -> t.toString().replace('.', '/').equals(SCREEN))) {
            failures.add("Unexpected @Mixin target " + mixin.name);
            return;
        }
        for (FieldNode field : mixin.fields) {
            if (annotation(field.visibleAnnotations, "Shadow") != null)
                member(SCREEN, field.name, field.desc, (field.access & ACC_STATIC) != 0, true);
        }
        for (MethodNode method : mixin.methods) {
            var inject = annotation(method.visibleAnnotations, "injection/Inject");
            if (inject == null) continue;
            if (!(value(inject, "method") instanceof List<?> names)) {
                failures.add("Missing @Inject selector " + method.name);
                continue;
            }
            if (!method.desc.equals(
                    "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V"))
                failures.add("Unexpected callback descriptor " + method.desc);
            if (!(value(inject, "at") instanceof List<?> points)
                    || points.stream()
                            .noneMatch(a -> "HEAD".equals(value((AnnotationNode) a, "value"))))
                failures.add("Missing @At(HEAD) " + method.name);
            for (Object name : names) {
                String selector = name.toString();
                int split = selector.indexOf('(');
                String desc = split < 0 ? "()V" : selector.substring(split);
                member(
                        SCREEN,
                        split < 0 ? selector : selector.substring(0, split),
                        desc,
                        (method.access & ACC_STATIC) != 0,
                        true);
            }
        }
    }

    private void member(String owner, String name, String desc, boolean isStatic, boolean mixin) {
        if (!owner.startsWith(ROOT)) return;
        boolean method = desc.startsWith("(");
        String member =
                (mixin ? "mixin " : isStatic ? "static " : "instance ")
                        + owner
                        + "."
                        + name
                        + (method ? "" : ":")
                        + desc;
        if (!members.add(member)) return;
        var cls = providers.get(owner);
        if (cls == null) {
            failures.add("Missing class " + owner);
            return;
        }
        int flags = -1;
        if (method) {
            for (var m : cls.methods)
                if (m.name.equals(name) && m.desc.equals(desc)) flags = m.access;
        } else {
            for (var f : cls.fields)
                if (f.name.equals(name) && f.desc.equals(desc)) flags = f.access;
        }
        if (flags == -1) failures.add("Missing member " + member);
        else if (((flags & ACC_STATIC) != 0) != isStatic)
            failures.add("Wrong static flag " + member);
        else if (!mixin && (flags & cls.access & ACC_PUBLIC) == 0)
            failures.add("Nonpublic " + member);
    }
}
