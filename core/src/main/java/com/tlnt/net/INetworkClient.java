package com.tlnt.net;

import com.tlnt.net.protocol.IMessage;

public interface INetworkClient {
   boolean isConnected();
   boolean isConnecting();
   void connectAndSetup();
   void sendTcp(IMessage message);
   void disconnect();
   void switchServer();
   void onDisconnected();
}
