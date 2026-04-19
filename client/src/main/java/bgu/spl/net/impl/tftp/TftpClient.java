package bgu.spl.net.impl.tftp;


import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Scanner;

import javax.naming.spi.DirStateFactory.Result;

import java.io.BufferedInputStream;
import org.omg.CORBA.portable.InputStream;
import org.omg.CORBA.portable.OutputStream;

public class TftpClient {
    //TODO: implement the main logic of the client, when using a thread per client the main logic goes here
   // private static final int SERVER_PORT = 7777; // Choose a suitable port number for TCP communication      
    public static BufferedOutputStream out;
    public static BufferedInputStream in;

    //mvn exec:java -Dexec.mainClass="bgu.spl.net.impl.tftp.TftpClient" -Dexec.args="127.0.0.1 7777"

    public static void main(String[] args) {  
        
        final Socket sock;
        TftpEncoderDecoder encoderDecoder=new TftpEncoderDecoder();
        TftpProtocol protocol=new TftpProtocol();

                if (args.length !=2) {
                    //System.out.println("Usage: java TftpClient <server_ip> <port> ");
                   // return;
                }
                //String serverAddress = args[0];
                //int SERVER_PORT = Integer.parseInt(args[1]);
                String serverAddress = "127.0.0.1";
                int SERVER_PORT = 7777;
                 try {
                     sock = new Socket(serverAddress, SERVER_PORT);
                     in = new BufferedInputStream(sock.getInputStream());
                     out = new BufferedOutputStream(sock.getOutputStream());
                } catch (IOException e) {
                                }

                    // Thread for reading from terminal
                    Thread terminalThread = new Thread(() -> {

                        try {

                            byte[] ans =null;
                            Scanner scanner=new Scanner(System.in);
                            while (!protocol.shouldTerminate()) {

                                String userInput=scanner.nextLine();
                                while(protocol.isWaiting){
                                    try {
                                        Thread.sleep(100);
                                    } catch (Exception e) {
                                        // TODO: handle exception
                                    }
                                    if(protocol.shouldTerminate){
                                        return;
                                    }
                                }
                                
                                String[] words = userInput.split("\\s+"); // Split the input line into words
                                byte[] beforeBytes=new byte[2];
                                if (words[0].equals("DIRQ")) { // Use .equals() for string comparison
                                    beforeBytes [0]=0 ;beforeBytes[1]=6; // First byte is 0, second byte is 6
                                    ans=beforeBytes;
                                    protocol.DIRQ=true;
                                    try {
                                        protocol.isWaiting=true;
                                            out.write(ans); //test
                                             out.flush(); //test
                                              } catch (IOException e) {
                                        e.printStackTrace();

                                         }
                                    continue;}
                                if (words[0].equals("DISC")) { // Use .equals() for string comparison
                                    beforeBytes [0]=0 ;beforeBytes[1]=10; // First byte is 0, second byte is 10                i thinke that we well have broblem othe the 10 
                                    ans=beforeBytes;
                                    try {
                                        protocol.isWaiting=true;
                                            out.write(ans);// test
                                             out.flush();//test
                                              } catch (IOException e) {
                                        e.printStackTrace();}
                                    protocol.DISC=true;
                                    continue;                          
                                   }
                                if (words[0].equals("LOGRQ")) { // Use .equals() for string comparison
                                     beforeBytes [0]=0 ;beforeBytes[1]=7;} // First byte is 0, second byte is 7
                                else if(words[0].equals("DELRQ")){
                                    beforeBytes [0]=0 ;beforeBytes[1]=8;} // First byte is 0, second byte is 8
                                else if(words[0].equals("RRQ")){
                                    String workingDirectory = System.getProperty("user.dir");
                                    protocol.fileName = words[1];
                                    protocol.file= new File(workingDirectory, protocol.fileName);
                                    if (protocol.file.exists()) {
                                    System.out.println("ERROR file already exists");}
                                    protocol.file.createNewFile();
                                   protocol.RRQ=true;
                                
                                    beforeBytes [0]=0 ;beforeBytes[1]=1;} // First byte is 0, second byte is 1
                                else if(words[0].equals("WRQ")){
                                    protocol.fileName = words[1];
                                     protocol.file = new File(protocol.fileName);

                                    if (!protocol.file.exists()) {
                                        System.out.println(" ERROR file does not exists");
                                        continue;
                                    }
                                    protocol.WRQ=true;
                                    beforeBytes [0]=0 ;beforeBytes[1]=2;

                                } // First byte is 0, second byte is 2

                                
                                    byte[] wordBytes = words[1].getBytes("UTF-8"); // Convert the second word to bytes using UTF-8
                                    byte[] afterBytes = {0}; // Last byte is 0
                                    
                                    // Combine the byte arrays into one
                                    byte[] combinedBytes = new byte[beforeBytes.length + wordBytes.length + afterBytes.length];
                                    System.arraycopy(beforeBytes, 0, combinedBytes, 0, beforeBytes.length);
                                    System.arraycopy(wordBytes, 0, combinedBytes, beforeBytes.length, wordBytes.length);
                                    System.arraycopy(afterBytes, 0, combinedBytes, beforeBytes.length + wordBytes.length, afterBytes.length);
                                     try {
                                        ans=combinedBytes;
                                        protocol.isWaiting=true;
                                        if(protocol.WRQ){
                                            if(!protocol.failIsReal(wordBytes)){
                                                continue;
                                            }

                                        }
                                            out.write(ans);// test
                                             out.flush();//test
                                              } catch (IOException e) {
                                        e.printStackTrace();

                                         }                                    
                                
                                
                            }
                            System.out.println("client is over ");//test
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                    });
                    terminalThread.start();
                    protocol.keyborThread=terminalThread;

        
                    // Thread for reading from server
                    Thread serverThread = new Thread(() -> {
                        try {
                            int read=-1;
                            while ((read = in.read()) >= 0) {
                                // Process the byte read from the server here if needed
                                byte[]ans= encoderDecoder.decodeNextByte((byte)read);
                                if(ans!=null){//BCAST
                                    if(ans[1]==9){
                                        protocol.handleBicast(ans);} 
                                    if(ans[1]==4){//ACK
                                         protocol.blokeNumber= bytesToInt(Arrays.copyOfRange(ans, 2, 4));
                                        System.out.println("ACK "+protocol.blokeNumber);
                                        if(!protocol.WRQ){
                                            if(protocol.DISC){
                                                protocol.shouldTerminate=true;
                                            }
                                            protocol.isWaiting=false;
                                            } 
                                        else{//i need to send the data
                                            //if it is the first blocke so bloke number = 0   and we need to splet all the data 
                                            if(protocol.blokeNumber==0){
                                            Path filePath = Paths.get(protocol.fileName);
                                           byte[] fileContent = Files.readAllBytes(filePath);
                                            protocol.allData =protocol.splitDataIntoBlocks(fileContent,fileContent.length);
                                            try {
                                                out.write(protocol.handleDataSending());// test
                                                 out.flush();//test
                                                  } catch (IOException e) {
                                            e.printStackTrace();
                                             }                                       
                                             }else{
                                                try {
                                                    out.write(protocol.handleDataSending());// test
                                                     out.flush();//test
                                                      } catch (IOException e) {
                                                e.printStackTrace();
                                                 }                                        
                                                }


                                        }
                                        }   
   
                                    if(ans[1]==5){
                                            protocol.handleError(ans);
                                    }if(ans[1]==3){
                                        byte[] ackData=new byte [ 4 ];
                                        ackData[0]=0;     ackData[1]=4;     ackData[2]=ans[4];   ackData[3]=ans[5];
                                        try {
                                                out.write(ackData);// test
                                                 out.flush();//test
                                                  } catch (IOException e) {
                                            e.printStackTrace();
                                             }
                                        if(protocol.RRQ){
                                            protocol.handleRRQ(ans);
                                        }   
                                        else if(protocol.DIRQ){
                                            protocol.handleDirq(ans);
                                        } 

                                    }}

                                                                        
                                        

                                   
                                                  
                                   
                            }
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                    });
                    serverThread.start();
                    protocol.serveThread=serverThread;
        
                    // Wait for threads to finish
                    try {
                        terminalThread.join();
                        serverThread.join();

                    } catch (InterruptedException e) {
                        // TODO Auto-generated catch block
                        e.printStackTrace();
                    }
        

            }
            public static int bytesToInt(byte[] bytes) {
                return ((bytes[0] & 0xFF) << 8) | (bytes[1] & 0xFF);
            }
}
        
        

