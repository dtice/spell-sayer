package com.spellsayer;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Checks that a file is a WAV which the audio player supports, so that the user finds out
 * when choosing it rather than when casting.
 */
final class WavFormat
{
	private static final int RIFF = 0x46464952;
	private static final int WAVE = 0x45564157;
	private static final int FMT = 0x20746d66;

	private static final int RIFF_HEADER_SIZE = 12;
	private static final int CHUNK_HEADER_SIZE = 8;
	private static final int FMT_SIZE = 16;
	private static final int EXTENSIBLE_FMT_SIZE = 26;

	private static final int PCM = 1;
	private static final int EXTENSIBLE = 0xFFFE;

	private WavFormat()
	{
	}

	/**
	 * @return true if the content is an 8 or 16-bit PCM WAV
	 */
	static boolean isSupported(byte[] content)
	{
		ByteBuffer wav = ByteBuffer.wrap(content).order(ByteOrder.LITTLE_ENDIAN);
		if (content.length < RIFF_HEADER_SIZE || wav.getInt(0) != RIFF || wav.getInt(8) != WAVE)
		{
			return false;
		}

		long pos = RIFF_HEADER_SIZE;
		while (pos + CHUNK_HEADER_SIZE <= content.length)
		{
			int chunk = (int) pos;
			long size = Integer.toUnsignedLong(wav.getInt(chunk + 4));
			int data = chunk + CHUNK_HEADER_SIZE;
			if (wav.getInt(chunk) == FMT)
			{
				return size >= FMT_SIZE && data + size <= content.length && isSupportedFormat(wav, data, size);
			}
			// Chunks are padded to an even length
			pos = data + size + (size & 1);
		}
		return false;
	}

	private static boolean isSupportedFormat(ByteBuffer wav, int fmt, long size)
	{
		int encoding = Short.toUnsignedInt(wav.getShort(fmt));
		if (encoding == EXTENSIBLE && size >= EXTENSIBLE_FMT_SIZE)
		{
			// The real encoding is at the start of the sub-format
			encoding = Short.toUnsignedInt(wav.getShort(fmt + 24));
		}
		int bits = Short.toUnsignedInt(wav.getShort(fmt + 14));
		return encoding == PCM && (bits == 8 || bits == 16);
	}
}
