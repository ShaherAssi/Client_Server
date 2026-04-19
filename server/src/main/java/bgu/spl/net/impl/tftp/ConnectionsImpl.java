package bgu.spl.net.impl.tftp;

import bgu.spl.net.srv.ConnectionHandler;
import bgu.spl.net.srv.Connections;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ConnectionsImpl<T> implements Connections<T> {

    public final Map<Integer, ConnectionHandlerImpl<T>> activeClients;

    public ConnectionsImpl() {
        activeClients = new ConcurrentHashMap<>();
    }

    @Override
    public boolean send(int connectionId, T msg) {
        ConnectionHandler<T> handler = activeClients.get(connectionId);
        if (handler != null) {
            handler.send(msg);
            return true;
        }
        return false; // Client not found
    }

    @Override
    public void send(String channel, T msg) {
        // Implementation for sending to channel, if needed
    }

    @Override
    public void disconnect(int connectionId) {
        try {activeClients.get(connectionId).close();}
        catch (Exception e) {}
        activeClients.remove(connectionId);
    }

    @Override
    public void connect(int connectionId, ConnectionHandler<T> handler) {
        activeClients.put(connectionId, (ConnectionHandlerImpl)handler);
    }

    public ConnectionHandlerImpl getConnectionHandler(int connectionId){
        return activeClients.get(connectionId);
    }
    public int size(){
        return activeClients.size();
    }
}
