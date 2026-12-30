package com.spellsayer;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class WavFormatTest
{
	private static byte[] wav(int encoding, int bits, int subFormat, boolean leadingChunk)
	{
		ByteBuffer b = ByteBuffer.allocate(100).order(ByteOrder.LITTLE_ENDIAN);
		b.put(ascii("RIFF")).putInt(92).put(ascii("WAVE"));
		if (leadingChunk)
		{
			// Odd length, so followed by a padding byte
			b.put(ascii("LIST")).putInt(3).put(new byte[4]);
		}
		b.put(ascii("fmt ")).putInt(40);
		b.putShort((short) encoding).putShort((short) 2).putInt(48000).putInt(192000).putShort((short) 4).putShort((short) bits);
		b.putShort((short) 22).putShort((short) bits).putInt(3).putShort((short) subFormat);
		return b.array();
	}

	private static byte[] ascii(String s)
	{
		return s.getBytes(StandardCharsets.US_ASCII);
	}

	@Test
	public void acceptsPcm()
	{
		assertTrue(WavFormat.isSupported(wav(1, 16, 0, false)));
		assertTrue(WavFormat.isSupported(wav(1, 8, 0, false)));
		assertTrue(WavFormat.isSupported(wav(1, 16, 0, true)));
		assertTrue(WavFormat.isSupported(wav(0xFFFE, 16, 1, false)));
	}

	@Test
	public void rejectsOtherFormats()
	{
		assertFalse(WavFormat.isSupported(wav(1, 24, 0, false)));
		assertFalse(WavFormat.isSupported(wav(3, 32, 0, false)));
		assertFalse(WavFormat.isSupported(wav(0xFFFE, 16, 3, false)));
	}

	@Test
	public void rejectsTruncatedFiles()
	{
		byte[] wav = wav(1, 16, 0, true);
		for (int length = 0; length < 50; length++)
		{
			assertFalse(WavFormat.isSupported(Arrays.copyOf(wav, length)));
		}
	}

	@Test
	public void rejectsHugeChunkSize()
	{
		byte[] wav = wav(1, 16, 0, true);
		ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN).putInt(16, -1);
		assertFalse(WavFormat.isSupported(wav));
	}
}
