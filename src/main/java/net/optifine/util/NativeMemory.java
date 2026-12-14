package net.optifine.util;

import net.minecraft.src.Config;

import java.lang.management.BufferPoolMXBean;
import java.lang.management.ManagementFactory;
import java.util.List;
import java.util.Locale;

public class NativeMemory
{
    private static final LongSupplier bufferAllocatedSupplier = new LongSupplier()
    {
        public long getAsLong()
        {
            return getDirectBufferMemoryUsed();
        }
    };
    private static final LongSupplier bufferMaximumSupplier = new LongSupplier()
    {
        public long getAsLong()
        {
            return getMaxDirectMemory();
        }
    };

    public static long getBufferAllocated()
    {
        return bufferAllocatedSupplier.getAsLong();
    }

    public static long getBufferMaximum()
    {
        return bufferMaximumSupplier.getAsLong();
    }

    private static long getDirectBufferMemoryUsed()
    {
        try
        {
            long total = 0L;
            List<BufferPoolMXBean> pools = ManagementFactory.getPlatformMXBeans(BufferPoolMXBean.class);

            for (BufferPoolMXBean bufferPoolMXBean : pools)
            {
                if ("direct".equals(bufferPoolMXBean.getName()))
                {
                    total += bufferPoolMXBean.getMemoryUsed();
                }
            }

            return total;
        }
        catch (Throwable throwable)
        {
            Config.warn("" + throwable.getClass().getName() + ": " + throwable.getMessage());
            return -1L;
        }
    }

    private static long getMaxDirectMemory()
    {
        try
        {
            for (String argument : ManagementFactory.getRuntimeMXBean().getInputArguments())
            {
                String prefix = "-XX:MaxDirectMemorySize=";

                if (argument.startsWith(prefix))
                {
                    long size = parseMemorySize(argument.substring(prefix.length()));

                    if (size > 0L)
                    {
                        return size;
                    }

                    break;
                }
            }

            return Runtime.getRuntime().maxMemory();
        }
        catch (Throwable throwable)
        {
            Config.warn("" + throwable.getClass().getName() + ": " + throwable.getMessage());
            return -1L;
        }
    }

    private static long parseMemorySize(String value)
    {
        String text = value.trim().toLowerCase(Locale.ROOT);
        long multiplier = 1L;

        if (text.endsWith("k"))
        {
            multiplier = 1024L;
            text = text.substring(0, text.length() - 1);
        }
        else if (text.endsWith("m"))
        {
            multiplier = 1024L * 1024L;
            text = text.substring(0, text.length() - 1);
        }
        else if (text.endsWith("g"))
        {
            multiplier = 1024L * 1024L * 1024L;
            text = text.substring(0, text.length() - 1);
        }
        else if (text.endsWith("t"))
        {
            multiplier = 1024L * 1024L * 1024L * 1024L;
            text = text.substring(0, text.length() - 1);
        }

        return Long.parseLong(text) * multiplier;
    }
}
