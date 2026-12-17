package dev.prewarm;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Minimal class-file reader for constant-pool class names and string values.
 *
 * <p>It intentionally does not parse or execute bytecode. All data returned is
 * metadata already present in the class file.</p>
 */
public final class ClassFileParser {
	public record Result(Set<String> referencedClasses, Set<String> stringValues, String superName) {
	}

	private ClassFileParser() {
	}

	public static Result parse(byte[] bytes) throws IOException {
		if (bytes == null || bytes.length < 10) {
			throw new IOException("truncated class file");
		}
		DataInputStream input = new DataInputStream(new ByteArrayInputStream(bytes));
		if (input.readInt() != 0xCAFEBABE) {
			throw new IOException("invalid class file magic");
		}
		input.readUnsignedShort(); // minor version
		input.readUnsignedShort(); // major version

		int constantPoolCount = input.readUnsignedShort();
		String[] utf8 = new String[constantPoolCount];
		int[] classNameIndexes = new int[constantPoolCount];
		int[] stringIndexes = new int[constantPoolCount];

		for (int index = 1; index < constantPoolCount; index++) {
			int tag = input.readUnsignedByte();
			switch (tag) {
				case 1 -> utf8[index] = input.readUTF();
				case 3, 4 -> input.skipBytes(4);
				case 5, 6 -> {
					input.skipBytes(8);
					index++;
				}
				case 7 -> classNameIndexes[index] = input.readUnsignedShort();
				case 8 -> stringIndexes[index] = input.readUnsignedShort();
				case 9, 10, 11, 12, 17, 18 -> input.skipBytes(4);
				case 15 -> input.skipBytes(3);
				case 16 -> input.skipBytes(2);
				case 19, 20 -> input.skipBytes(2);
				default -> throw new IOException("unknown constant pool tag " + tag);
			}
		}

		input.readUnsignedShort(); // access flags
		input.readUnsignedShort(); // this class
		int superClassIndex = input.readUnsignedShort();

		Set<String> referencedClasses = new LinkedHashSet<>();
		Set<String> stringValues = new LinkedHashSet<>();
		for (int index = 1; index < constantPoolCount; index++) {
			if (classNameIndexes[index] != 0) {
				String className = utf8[classNameIndexes[index]];
				if (className != null) {
					referencedClasses.add(className);
				}
			}
			if (stringIndexes[index] != 0) {
				String value = utf8[stringIndexes[index]];
				if (value != null) {
					stringValues.add(value);
				}
			}
		}

		String superName = superClassIndex == 0 ? null : utf8[classNameIndexes[superClassIndex]];
		return new Result(Set.copyOf(referencedClasses), Set.copyOf(stringValues), superName);
	}
}
