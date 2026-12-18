package com.tlnt.net;

import com.tlnt.net.protocol.IMessage;

public final class HandleMessageTask implements Runnable {
   public com.tlnt.net.protocol.IMessage message;
   public com.tlnt.net.MessageHandler messageHandler;
   public HandleMessageTask(MessageHandler messageHandler, IMessage message) {
      super();
      this.messageHandler = messageHandler;
      this.message = message;
   }

   @Override
   public final void run() {
      MessageHandler.getInstance().dispatchMessage(this.message);
   }
}
