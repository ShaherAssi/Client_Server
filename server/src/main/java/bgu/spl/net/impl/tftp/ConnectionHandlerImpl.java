package bgu.spl.net.impl.tftp;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.net.Socket;

import bgu.spl.net.api.BidiMessagingProtocol;
import bgu.spl.net.api.MessageEncoderDecoder;
import bgu.spl.net.srv.ConnectionHandler;

public class ConnectionHandlerImpl<T> implements Runnable, ConnectionHandler<T> {
    public final TftpProtocol protocol;
    public final TftpEncoderDecoder encdec;
    public final Socket sock;
    public BufferedInputStream in;
    public BufferedOutputStream out;
    public volatile boolean connected = true;

    public ConnectionHandlerImpl(Socket sock, TftpProtocol protocol, TftpEncoderDecoder encdec) {
        this.sock = sock;
        this.protocol = protocol;
        this.encdec = encdec;
      }
      
        public void run() {
            try (Socket sock = this.sock) { //just for automatic closing
                int read;
    
                in = new BufferedInputStream(sock.getInputStream());
                out = new BufferedOutputStream(sock.getOutputStream());

                while (!protocol.shouldTerminate() && connected && (read = in.read()) >= 0) {
                    byte[] nextMessage = (byte[]) encdec.decodeNextByte((byte) read);
                    if (nextMessage != null) {
                       protocol.process(nextMessage);//need to make shore that it is send to the client
                       
                    }
                }
            } catch (IOException ex) {
                ex.printStackTrace();
            }
    
        }
    @Override
    public void close() throws IOException {
        connected = false;
        sock.close();
    }

    @Override
    public void send( T msg) {
        // TODO Auto-generated method stub
        try {
            out.write(encdec.encode((byte[])msg));
            out.flush();
        } catch (IOException e) {
            // TODO: handle exception
            e.printStackTrace();

        }
    }
    
}

