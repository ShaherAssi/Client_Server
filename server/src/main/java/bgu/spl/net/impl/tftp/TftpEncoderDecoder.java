package bgu.spl.net.impl.tftp;

import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;

import bgu.spl.net.api.MessageEncoderDecoder;

public class TftpEncoderDecoder implements MessageEncoderDecoder<byte[]> {
    //TODO: Implement here the TFTP encoder and decoder
    private LinkedList<Byte> byteslist =new LinkedList<>();
    private byte[] ans =null ;

    @Override
    public byte[] decodeNextByte(byte nextByte) {
        // TODO: implement this
        byteslist.add(nextByte);
        if(byteslist.size()==1)return null;
        // framing 
        if(byteslist.get(0)==0 && (byteslist.get(1)==7||byteslist.get(1)==8||byteslist.get(1)==1||byteslist.get(1)==2)){
            if(nextByte==0){
                 
                                        ans=listToArray(byteslist);
                 byteslist=new LinkedList<>();//clean the byte array 
                return ans;
            }}
        if(byteslist.get(0)==0 && (byteslist.get(1)==6||byteslist.get(1)==10) ){
             
                                    ans=listToArray(byteslist);
             byteslist=new LinkedList<>();//clean the byte array 
            return ans;
        }
        if(byteslist.get(0)==0 &&byteslist.get(1)==4 ){
            if(byteslist.size()==4){
                 
                                        ans=listToArray(byteslist);
                 byteslist=new LinkedList<>();//clean the byte array  
                return ans;
            }
        }
        if (byteslist.get(0) ==0 && byteslist.get(1) == 3) {
            // Handle DATA message with opcode 3
            if (byteslist.size() >= 4) {
                Short blockSize =  ( short ) ((( short ) byteslist.get(2)) << 8 | ( short ) ( byteslist.get(3)) );
                if (byteslist.size() == 6 + blockSize) {
                     
                        ans=listToArray(byteslist);
                     byteslist=new LinkedList<>(); //clean the byte array 
                    return ans;
                }
            }
        }
        if(byteslist.get(0) ==0 && byteslist.get(1) == 5){
                    if(nextByte==0 && byteslist.size()>4){
                         
                        ans=listToArray(byteslist);
                         byteslist=new LinkedList<>(); //clean the byte array 
                        return ans;

                    }
                }

            
            if(byteslist.get(0) == 0 && byteslist.get(1) == 9){
                if(byteslist.size()>3){//len>3
                    if(nextByte==0){
                         
                        ans=listToArray(byteslist);
                        byteslist=new LinkedList<>();
                        return ans;
                    }
                }
            }

        
       
        return null;
    }   

    @Override
    public byte[] encode(byte[] message) {
        //TODO: implement this
        return message;
    }
   
    public byte[] listToArray(LinkedList<Byte> list){
        byte[] send= new byte[list.size()];
        int index =0;
        for (Byte byteTOAdd : list) {
            send[index]=byteTOAdd;
            index++;
            

            
        }
    return send ; }

}
