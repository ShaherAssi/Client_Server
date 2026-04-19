package bgu.spl.net.impl.tftp;

import java.util.function.Supplier;

public class Main {
    public static void main(String[] args) {
        
        // Supplier for TftpProtocol
        Supplier<TftpProtocol> protocolSupplier = () -> new TftpProtocol();
        
        // Supplier for TftpEncoderDecoder
        Supplier<TftpEncoderDecoder> encoderDecoderSupplier = () -> new TftpEncoderDecoder();
        
        // Instantiate the server with the suppliers
        TftpServer server = new TftpServer<>(7777, protocolSupplier, encoderDecoderSupplier);
        
        // Start the server
        server.serve();
    }
}

