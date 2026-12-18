package com.tlnt.net.protocol;

public interface IMessageReader {
   boolean readBoolean();

   byte readByte();

   short readShort();

   int readInt();

   long readLong();

   float readFloat();

   String readString();

   byte[] readBytes();
}
