package com.tlnt.net.protocol;

public interface IMessage extends IMessageReader {
   byte[] getBytes();

   void close();

   byte getOpcode();
}
