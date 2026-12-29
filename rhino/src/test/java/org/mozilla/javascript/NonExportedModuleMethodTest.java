/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.javascript;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.FileInputStream;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mozilla.javascript.lc.type.TypeInfoFactory;

/**
 * SVY-21337 regression test for the reroute in {@code MemberBox.invoke}.
 *
 * <p>When a public method's declaring class lives in a non-exported JPMS package (e.g. {@code
 * sun.nio.ch.FileChannelImpl}), a direct reflective invoke throws {@link
 * java.lang.reflect.InaccessibleObjectException}/{@link IllegalAccessException}. Rhino must recover
 * by rerouting to the same method on a public supertype/interface (e.g. {@code
 * java.nio.channels.FileChannel.read}).
 *
 * <p>The rhino 1.9.0 update re-activated a guard {@code if (!Modifier.isPublic(declaringClass))}
 * around that reroute. {@code FileChannelImpl} is itself public, so the guard skipped the reroute,
 * leaving the invoke to fail and breaking svyIO.zip()/channelCopy (0-byte files). Removing the
 * guard restored the 2026.3 behavior.
 *
 * <p>This test goes through {@code MemberBox.invoke} (package-private, same package as this test),
 * so it fails if the guard is ever re-introduced. A plain end-to-end script cannot catch the
 * regression because {@code JavaMembers} member discovery often resolves to an accessible overload
 * before the reroute is reached.
 */
@Tag("servoy")
class NonExportedModuleMethodTest {

    @Test
    void invokeReroutesAMethodOfANonExportedPublicClass(@TempDir Path dir) throws Exception {
        Path file = Files.write(dir.resolve("content.txt"), "hello".getBytes());
        try (FileInputStream in = new FileInputStream(file.toFile());
                FileChannel channel = in.getChannel()) {
            // Reflection on the JDK class is the point of the test: the Method must be the one of
            // the non-exported implementation class (sun.nio.ch.FileChannelImpl), which is what a
            // script gets from the runtime channel.
            Method implRead = channel.getClass().getMethod("read", ByteBuffer.class);
            MemberBox box = new MemberBox(implRead, TypeInfoFactory.GLOBAL);

            Object bytesRead = box.invoke(channel, new Object[] {ByteBuffer.allocate(1024)});

            assertEquals(5, ((Number) bytesRead).intValue());
        }
    }
}
