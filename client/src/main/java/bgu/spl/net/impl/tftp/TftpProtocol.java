package bgu.spl.net.impl.tftp;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Array;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedList;

import javax.print.FlavorException;

import bgu.spl.net.api.MessagingProtocol;

public class TftpProtocol implements MessagingProtocol<byte[]> {
    volatile boolean shouldTerminate=false;
    volatile boolean isWaiting=false;
    Thread keyborThread;
    Thread serveThread;
    volatile boolean WRQ;
    volatile boolean RRQ;
    volatile boolean DIRQ;
    LinkedList<String> namesList=new LinkedList<>();
    byte[]nameBytes= new byte[520];
    int index = 0;
    File file;
    String fileName;
    byte[][] allData ;
    int blokeNumber=1;
    int i=0;
    int blokeNumberData=1;
    volatile boolean DISC=false;


    @Override
    public byte[] process(byte[] msg) {
        // TODO Auto-generated method stu
        byte ans [] = null;
        
   

        
       
        
        return ans ;
        
        
    }

    @Override
    public boolean shouldTerminate() {
        // TODO Auto-generated method stub
        return shouldTerminate;
    }
    public void handleBicast(byte[]msg){
        String status="";
        String fileName = new String(Arrays.copyOfRange(msg, 3, msg.length - 1), StandardCharsets.UTF_8);
        if(msg[2]== 0 ){
            status="del";
        }else{
            status="add";
        }
        System.out.println("BCAST "+status+" "+fileName);}

        public boolean failIsReal(byte [] name){
            String fileName = new String(name, StandardCharsets.UTF_8);
            String workingDirectory = System.getProperty("user.dir");
            File file = new File(workingDirectory, fileName);
            if (file.exists()) {
                return true;}
            System.out.println("Error file does not exists "); 
            return false;       }


    public void handleError(byte[]error){ //   dooo i need to resev the error msg in all errors or gast when its 0 
        int errorCode = bytesToInt(Arrays.copyOfRange(error, 2, 4));
        String errorMsg = new String(Arrays.copyOfRange(error, 4, error.length - 1), StandardCharsets.UTF_8);
        System.out.println("ERROR "+errorCode+" "+errorMsg);
        isWaiting=false;
        if(errorCode==6){
            WRQ=false;
            if(RRQ){
            RRQ=false;
            file.delete();
            file=null;}
            DIRQ=false;
            DISC=false;
            }
        if(errorCode==5){
            WRQ=false;
        }
        if(errorCode==2||errorCode==1){
            RRQ=false;
            if(file!=null){
            file.delete();}
            file=null;
        }
    }
    

    public int bytesToInt(byte[] bytes) {
        return ((bytes[0] & 0xFF) << 8) | (bytes[1] & 0xFF);
    }

    public void handleRRQ(byte[] data){
        byte[] sizeBytes={data[2],data[3]};//Packet size
        int Packet= bytesToInt(sizeBytes);

        try (FileOutputStream fos = new FileOutputStream(file, true)) {
            byte[] TOADD=new byte[data.length-6];
            TOADD=Arrays.copyOfRange(data, 6, data.length);
            fos.write(TOADD);
        } catch (IOException e) {
        }
        if(Packet < 512){
            RRQ=false;
            file=null;
            isWaiting = false;
        }
    }

    public void handleDirq(byte[] data){
                    //the paket size is <512 = it is the last one
                    byte[] sizeBytes = {data[2], data[3]};//Packet size
                    int Packet = bytesToInt(sizeBytes);
                    for(int i = 6; i < data.length; i++){
                        nameBytes[index] = data[i];
                        index++;
                        if(data[i] == 0){
                            String faileName = new String(Arrays.copyOfRange(nameBytes, 0, index + 1), StandardCharsets.UTF_8);                //from bytes to array 
                            namesList.add(faileName);
                            nameBytes = new byte[520];
                            index = 0;
                        }
                        if (i == data.length - 1) {
                            String fileName = new String(Arrays.copyOfRange(nameBytes, 0, data.length), StandardCharsets.UTF_8);                //from bytes to array 
                            namesList.add(fileName);
                        }
                    }
                    if(Packet < 512) {
                        isWaiting=false;
                        nameBytes=new byte[520];
                        DIRQ = false;
                        for (String name : namesList) {
                            System.out.println(name);
                            }
                        namesList=new LinkedList<>();
                    }
                }

            public byte[][] splitDataIntoBlocks(byte[] dataBytes, int packetSize) {
                byte[][] data = new byte[(packetSize / 512 + 1)][];
                int dataIndex = 0;
                int arrayIndex = 0;
                while (dataIndex <= packetSize) {
                    if (packetSize - dataIndex > 512) {
                        data[arrayIndex] = Arrays.copyOfRange(dataBytes, dataIndex, dataIndex + 512);
                        arrayIndex++;
                    } else {
                        data[arrayIndex] = Arrays.copyOfRange(dataBytes, dataIndex, dataBytes.length);
                    }
                    dataIndex += 512;
                }
                return data;
            }
            public byte[] handleDataSending(){
                byte[] ans=new byte[allData[i].length+6];
                int packetSize=allData[i].length;
                    ans[0] = 0;
                    ans[1] = 3;
                    byte[] packetSizeByte = intToHexByteArray(packetSize);
                    ans[2] = packetSizeByte[0];
                    ans[3] = packetSizeByte[1];
                    byte[] currentBlockByte = intToHexByteArray(blokeNumberData);

                    ans[4] = currentBlockByte[0];
                    ans[5] = currentBlockByte[1];
                    for (int j = 6; j < ans.length; j++) {
                        ans[j] = allData[i][j - 6];
                    }

                
            i++;
            blokeNumberData++;
            if(packetSize<512){
                WRQ=false;
                blokeNumberData=1;
            i=0;}
            return ans ; }

            private static byte[] intToHexByteArray(int number) {
                byte[] byteArray = new byte[2];
                byteArray[0] = (byte) ((number >> 8) & 0xFF);
                byteArray[1] = (byte) (number & 0xFF);
                return byteArray;
            }
            }
