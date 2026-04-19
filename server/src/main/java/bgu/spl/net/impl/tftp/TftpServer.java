package bgu.spl.net.impl.tftp;
import bgu.spl.net.api.BidiMessagingProtocol;
import bgu.spl.net.api.MessageEncoderDecoder;
import bgu.spl.net.api.MessagingProtocol;
import bgu.spl.net.srv.BaseServer;
import bgu.spl.net.srv.BlockingConnectionHandler;
import bgu.spl.net.srv.Server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Vector;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
public class TftpServer<T> implements Server<T> {// do this implement add to whe calss is legal ? 
    //TODO: Implement this
    
        private final int port;
        private final Supplier<TftpProtocol> protocolFactory;// it need to be Tftp
        private final Supplier<TftpEncoderDecoder> encdecFactory;
        private ServerSocket sock;
        private Integer clientsID;
        public ConnectionsImpl cImpl;
        public List userList;
        public List filesInProcess=new LinkedList<>();
    
        public TftpServer(
            int port,
            Supplier<TftpProtocol> protocolFactory,
            Supplier<TftpEncoderDecoder> encdecFactory) {
        this.encdecFactory = encdecFactory;
        this.port = port;
        this.protocolFactory=protocolFactory;
        this.sock = null;
        this.clientsID=0; // i add this
        cImpl=new ConnectionsImpl<>();
        userList= new  Vector<>();
        filesInProcess=new LinkedList<>();
        //mvn exec:java -Dexec.mainClass="bgu.spl.net.impl.tftp.TftpServer" -Dexec.args="7777"

    }
    public static void main(String[] args) {
        
        // Supplier for TftpProtocol
        Supplier<TftpProtocol> protocolSupplier = () -> new TftpProtocol();
        
        // Supplier for TftpEncoderDecoder
        Supplier<TftpEncoderDecoder> encoderDecoderSupplier = () -> new TftpEncoderDecoder();
        
        // Instantiate the server with the suppliers
        TftpServer server = new TftpServer<>(Integer.parseInt( args[0]), protocolSupplier, encoderDecoderSupplier);
        
        // Start the server
        server.serve();
    }
    
    
    
        @Override
        public void serve() {
    
            try (ServerSocket serverSock = new ServerSocket(port)) {
                System.out.println("Server started");
    
                this.sock = serverSock; //just to be able to close
    
                while (!Thread.currentThread().isInterrupted()) {
    
                    Socket clientSock = serverSock.accept();
                    System.out.println(" new client ");
                    TftpProtocol pro=protocolFactory.get();
                    Integer id=clientsID;
                    clientsID++;
                    pro.start(id, cImpl);
                    pro.setUserList(userList);
                    pro.setServer(this);
                    ConnectionHandlerImpl<T> handler = new ConnectionHandlerImpl<T>(
                            clientSock,
                            pro,
                            encdecFactory.get());
                    cImpl.connect(id, handler);
                   execute(handler);
                }
            } catch (IOException ex) {
                System.out.println(" IO ERROR");
            }
    
            System.out.println("server closed!!!");
        }
    
        @Override
        public void close() throws IOException {
            if (sock != null)
                sock.close();
        }
    
        protected  void execute(ConnectionHandlerImpl<T>  handler){
        new Thread(handler).start();

    }}
    

