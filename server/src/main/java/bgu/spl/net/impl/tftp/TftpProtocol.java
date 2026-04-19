package bgu.spl.net.impl.tftp;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;

import bgu.spl.net.api.BidiMessagingProtocol;
import bgu.spl.net.srv.Connections;

public class TftpProtocol implements BidiMessagingProtocol<byte[]> {

    private int connectionId;
    public ConnectionsImpl cImpl;
    private boolean terminate = false;
    public List<String> usersList;
    public TftpServer server;
    public int blockNumber = 1;
    public boolean logedIn = false;
    public String username;
    public boolean recievedACK = false;
    public byte[][] dataToSend;
    public int indexForData = 0;
    public File file;
    public int count = 0;
    public String fileNameRRQ = "";

    public TftpProtocol() {}

    @Override
    public void start(int connectionId, Connections<byte[]> connections) {
        this.connectionId = connectionId;
        this.cImpl = (ConnectionsImpl) connections;
    }

    @Override
    public void process(byte[] message) {
        byte[] opcodeBytes = Arrays.copyOfRange(message, 0, 2);
        int opcode = bytesToInt(opcodeBytes);
        ConnectionHandlerImpl ch = cImpl.getConnectionHandler(connectionId);
        if (!ch.protocol.logedIn) {
            if (opcode != 7 && opcode <= 10 && opcode >= 1) {
                String error = "User not logged in";
                byte[] errorBytes = error.getBytes(StandardCharsets.UTF_8);
                byte[] errorMsg = new byte[error.length() + 5];
                errorMsg[0] = 0;
                errorMsg[1] = 5;
                errorMsg[2] = 0;
                errorMsg[3] = 6;
                errorMsg[errorMsg.length - 1] = 0;
                for (int i = 0; i < errorBytes.length; i++) {
                    errorMsg[i + 4] = errorBytes[i];
                }
                ERRORHandle(errorMsg);
                return;
            }
        }
        switch (opcode) {
            case 1:
                RRQHandle(message);
                break;

            case 2:
                WRQHandle(message);
                break;

            case 3:
                count += message.length - 6;
                recieveData(message);
                break;

            case 4:
                sendDataBlock(message);
                break;

            case 5:
                ERRORHandle(message);
                break;

            case 6:
                DIRQHandle(message);
                break;

            case 7:
                LOGRQHandle(message);
                break;

            case 8:
                DELRQHandle(message);
                break;

            case 9:
                BCASTHandle(message);
                break;

            case 10:
                DISCHandle();
                break;

            default:
                unknownOpCode();
                break;
        }
    }

    public boolean shouldTerminate() {
        return terminate;
    }

    public void LOGRQHandle(byte[] message) {
        if (logedIn) {
            String error = "User already logged in";
            byte[] errorBytes = error.getBytes(StandardCharsets.UTF_8);
            byte[] errorMsg = new byte[error.length() + 5];
            errorMsg[0] = 0;
            errorMsg[1] = 5;
            errorMsg[2] = 0;
            errorMsg[3] = 7;
            errorMsg[errorMsg.length - 1] = 0;
            for (int i = 0; i < errorBytes.length; i++) {
                errorMsg[i + 4] = errorBytes[i];
            }
            ERRORHandle(errorMsg);
            return;
        }
        byte[] usernameBytes = Arrays.copyOfRange(message, 2, message.length - 1);
        String username = new String(usernameBytes, StandardCharsets.UTF_8);
        boolean added = addUser(username);
        if (!added) {
            //Username already exists
            String errorMsg = "User already exists";
            byte[] errorMsgBytes = errorMsg.getBytes(StandardCharsets.UTF_8);
            byte[] errorHandleMsg = new byte[errorMsgBytes.length + 5]; //2 bytes for opcode + 2 bytes for errorCode + 1 byte for 0
            errorHandleMsg[0] = 0;
            errorHandleMsg[1] = 5;
            errorHandleMsg[2] = 0;
            errorHandleMsg[3] = 7;
            errorHandleMsg[errorHandleMsg.length - 1] = 0;
            for (int i = 4; i < errorHandleMsg.length - 1; i++) {
                errorHandleMsg[i] = errorMsgBytes[i - 4];
            }
            ERRORHandle(errorHandleMsg);
        } else {
            //Username added successfully
            this.username = username;
            logedIn = true;
            byte[] ackMsg = new byte[4];
            ackMsg[0] = 0;
            ackMsg[1] = 4;
            ackMsg[2] = 0;
            ackMsg[3] = 0;
            ACKHandle(ackMsg);
        }
    }

    public void DELRQHandle(byte[] message) {
        byte[] filenameBytes = new byte[message.length - 3];
        for (int i = 0; i < filenameBytes.length; i++) {
            filenameBytes[i] = message[i + 2];
        }
        String filename = new String(filenameBytes, StandardCharsets.UTF_8);
        Path filePath = Paths.get("C:/Users/shaher/Desktop/SPL_Assignments/Assignment3/server/Flies/" + filename);
        if (Files.exists(filePath)) {
            if (server.filesInProcess.contains(filename)) {
                String errorMsg = "Access violation, file cannot be deleted";
                byte[] errorMsgBytes = errorMsg.getBytes(StandardCharsets.UTF_8);
                byte[] errorHandleMsg = new byte[errorMsgBytes.length + 5]; //2 bytes for opcode + 2 bytes for errorCode + 1 byte for 0
                errorHandleMsg[0] = 0;
                errorHandleMsg[1] = 5;
                errorHandleMsg[2] = 0;
                errorHandleMsg[3] = 2;
                errorHandleMsg[errorHandleMsg.length - 1] = 0;
                for (int i = 4; i < errorHandleMsg.length - 1; i++) {
                    errorHandleMsg[i] = errorMsgBytes[i - 4];
                }
                ERRORHandle(errorHandleMsg);
                return;
            }
            try {
                Files.delete(filePath);
            } catch (Exception e) {
                System.err.println("Error deleting file: " + e.getMessage());
                //if reached here try checking if the file is open or being used.
            }
            //send ack
            byte[] ackMsg = new byte[4];
            ackMsg[0] = 0;
            ackMsg[1] = 4;
            ackMsg[2] = 0;
            ackMsg[3] = 0;
            ACKHandle(ackMsg);
            //send bcast
            byte[] bcastMsg = new byte[filenameBytes.length + 4];
            bcastMsg[0] = 0;
            bcastMsg[1] = 9;
            bcastMsg[2] = 0;
            bcastMsg[bcastMsg.length - 1] = 0;
            for (int i = 0; i < filenameBytes.length; i++) {
                bcastMsg[i + 3] = filenameBytes[i];
            }
            BCASTHandle(bcastMsg);
        } else {
            //File doesn't exist
            String error = "File not found";
            byte[] errorBytes = error.getBytes(StandardCharsets.UTF_8);
            byte[] errorMsg = new byte[error.length() + 5];
            errorMsg[0] = 0;
            errorMsg[1] = 5;
            errorMsg[2] = 0;
            errorMsg[3] = 1;
            errorMsg[errorMsg.length - 1] = 0;
            for (int i = 0; i < errorBytes.length; i++) {
                errorMsg[i + 4] = errorBytes[i];
            }
            ERRORHandle(errorMsg);
        }
    }

    public void RRQHandle(byte[] message) {
        byte[] filenameBytes = Arrays.copyOfRange(message, 2, message.length - 1);
        String filename = new String(filenameBytes, StandardCharsets.UTF_8);
        if (server.filesInProcess.contains(filename)) { // why you are null broooo 
            String errorMsg = "Access violation, file cannot be read";
            byte[] errorMsgBytes = errorMsg.getBytes(StandardCharsets.UTF_8);
            byte[] errorHandleMsg = new byte[errorMsgBytes.length + 5]; //2 bytes for opcode + 2 bytes for errorCode + 1 byte for 0
            errorHandleMsg[0] = 0;
            errorHandleMsg[1] = 5;
            errorHandleMsg[2] = 0;
            errorHandleMsg[3] = 2;
            errorHandleMsg[errorHandleMsg.length - 1] = 0;
            for (int i = 4; i < errorHandleMsg.length - 1; i++) {
                errorHandleMsg[i] = errorMsgBytes[i - 4];
            }
            ERRORHandle(errorHandleMsg);
            return;
        }
        Path filePath = Paths.get("C:/Users/shaher/Desktop/SPL_Assignments/Assignment3/server/Flies/" + filename);
        if (Files.exists(filePath)) {
            
            server.filesInProcess.add(filename);
            fileNameRRQ = filename;
            try {
                byte[] fileContent = Files.readAllBytes(filePath);
                int packetSize = fileContent.length;
                byte[][] splitData = splitDataIntoBlocks(fileContent, packetSize);
                dataToSend = splitData;
                indexForData = 0;
                byte[] dataHandleMsg = new byte[dataToSend[indexForData].length + 6];
                dataHandleMsg[0] = 0;
                dataHandleMsg[1] = 3;
                byte[] packetSizeByte = intToHexByteArray(dataToSend[indexForData].length);
                dataHandleMsg[2] = packetSizeByte[0];
                dataHandleMsg[3] = packetSizeByte[1];
                byte[] blockNumberByte = intToHexByteArray(blockNumber);
                dataHandleMsg[4] = blockNumberByte[0];
                dataHandleMsg[5] = blockNumberByte[1];
                for (int i = 0; i < dataToSend[indexForData].length; i++) {
                    dataHandleMsg[i + 6] = dataToSend[indexForData][i];
                }
                DATAHandle(dataHandleMsg);
                indexForData++;
                if (indexForData == dataToSend.length)
                    indexForData = 0;
            } catch (IOException e) {
                e.printStackTrace();
                // Handle the exception according to your needs
            }
        } else {
            // File doesn't exist
            String error = "File not found";
            byte[] errorBytes = error.getBytes(StandardCharsets.UTF_8);
            byte[] errorMsg = new byte[errorBytes.length + 5];
            errorMsg[0] = 0;
            errorMsg[1] = 5;
            errorMsg[2] = 0;
            errorMsg[3] = 1;
            errorMsg[errorMsg.length - 1] = 0;
            for (int i = 0; i < errorBytes.length; i++) {
                errorMsg[i + 4] = errorBytes[i];
            }
            ERRORHandle(errorMsg);
        }
    }

    public void WRQHandle(byte[] message) {
        byte[] filenameBytes = Arrays.copyOfRange(message, 2, message.length - 1);
        String filename = new String(filenameBytes, StandardCharsets.UTF_8);
        if (server.filesInProcess.contains(filename)) {
            String errorMsg = "Access violation, file cannot be written";
            byte[] errorMsgBytes = errorMsg.getBytes(StandardCharsets.UTF_8);
            byte[] errorHandleMsg = new byte[errorMsgBytes.length + 5]; //2 bytes for opcode + 2 bytes for errorCode + 1 byte for 0
            errorHandleMsg[0] = 0;
            errorHandleMsg[1] = 5;
            errorHandleMsg[2] = 0;
            errorHandleMsg[3] = 2;
            errorHandleMsg[errorHandleMsg.length - 1] = 0;
            for (int i = 4; i < errorHandleMsg.length - 1; i++) {
                errorHandleMsg[i] = errorMsgBytes[i - 4];
            }
            ERRORHandle(errorHandleMsg);
            return;
        }
        Path filePath = Paths.get("C:/Users/shaher/Desktop/SPL_Assignments/Assignment3/server/Flies/" + filename);
        if (Files.exists(filePath)) {
            //File already exists
            String error = "File already exists";
            byte[] errorBytes = error.getBytes(StandardCharsets.UTF_8);
            byte[] errorMsg = new byte[errorBytes.length + 5];
            errorMsg[0] = 0;
            errorMsg[1] = 5;
            errorMsg[2] = 0;
            errorMsg[3] = 5;
            errorMsg[errorMsg.length - 1] = 0;
            for (int i = 0; i < errorBytes.length; i++) {
                errorMsg[i + 4] = errorBytes[i];
            }
            ERRORHandle(errorMsg);
        } else {
            //File doesnt exist, tell client he can transfer.
            file = new File("C:/Users/shaher/Desktop/SPL_Assignments/Assignment3/server/Flies/" + filename);
            server.filesInProcess.add(filename);
            try { file.createNewFile(); }
            catch (Exception e) {}
            byte[] ackMsg = new byte[4];
                ackMsg[0] = 0;
                ackMsg[1] = 4;
                ackMsg[2] = 0;
                ackMsg[3] = 0;
                ACKHandle(ackMsg);
        }
    }

    public void DIRQHandle(byte[] message) {
        //List of all the files in Files.
        File dir = new File("C:/Users/shaher/Desktop/SPL_Assignments/Assignment3/server/Flies");
        File[] files = dir.listFiles();
        if (files.length == 0) {
            byte[] emptyMsg = new byte[6];
            emptyMsg[0] = 0;
            emptyMsg[1] = 3;
            emptyMsg[2] = 0;
            emptyMsg[3] = 0;
            byte[] blockNumberBytes = intToHexByteArray(blockNumber);
            emptyMsg[4] = blockNumberBytes[0];
            emptyMsg[5] = blockNumberBytes[1];
            DATAHandle(emptyMsg);
            return;
        }
        byte[][] filesByte = new byte[files.length][];
        int bytesCount = files.length - 1 + 6; //n-1 zeros between n files, and 6 bytes for DATAHandle.
        for (int i = 0; i < files.length; i++) {
            filesByte[i] = files[i].getName().getBytes(StandardCharsets.UTF_8);
            bytesCount += filesByte[i].length;
        }
        int index = 0;
        byte[] dataToSplit = new byte[bytesCount - 6];
        for (int i = 0; i < filesByte.length; i++) {
            for (int j = 0; j < filesByte[i].length; j++) {
                dataToSplit[index] = filesByte[i][j];
                index++;
            }
            if (i < filesByte.length - 1)
                dataToSplit[index] = 0; //between every 2 file names.
            index++;
        }
        dataToSend = splitDataIntoBlocks(dataToSplit, bytesCount - 6);
        indexForData = 0;
        byte[] dataHandleMsg = new byte[dataToSend[0].length + 6];
        dataHandleMsg[0] = 0;
        dataHandleMsg[1] = 3;
        byte[] packetSizeBytes = intToHexByteArray(dataToSend[0].length);
        dataHandleMsg[2] = packetSizeBytes[0];
        dataHandleMsg[3] = packetSizeBytes[1];
        byte[] blockNumberBytes = intToHexByteArray(blockNumber);
        dataHandleMsg[4] = blockNumberBytes[0];
        dataHandleMsg[5] = blockNumberBytes[1];
        for (int i = 0; i < dataToSend[0].length; i++) {
            dataHandleMsg[i + 6] = dataToSend[0][i];
        }
        DATAHandle(dataHandleMsg);
        indexForData++;
        if (indexForData == dataToSend.length) {
            indexForData = 0;
        }
    }

    public void DISCHandle() {
        // Send DISC packet
        
        byte[] ackMsg = new byte[4];
        ackMsg[0] = 0;
        ackMsg[1] = 4;
        byte[] blockNumberBytes = intToHexByteArray(0);
        ackMsg[2] = blockNumberBytes[0];
        ackMsg[3] = blockNumberBytes[1];
        ACKHandle(ackMsg);
        usersList.remove(username);
        cImpl.disconnect(connectionId);
        terminate = true;
    }

    public void DATAHandle(byte[] message) {
        int packetSize = bytesToInt(Arrays.copyOfRange(message, 2, 4));
        int currentBlock = bytesToInt(Arrays.copyOfRange(message, 4, 6));
        byte[] dataBytes = Arrays.copyOfRange(message, 6, message.length);
        cImpl.send(connectionId, message);
        blockNumber++;
    }

    public void BCASTHandle(byte[] message) {
        boolean added = message[2] == 1;
        String fileName = new String(Arrays.copyOfRange(message, 3, message.length - 2), StandardCharsets.UTF_8);
        String status;
        if (added) status = "added";
        else status = "deleted";
        for (int i = 0; i < cImpl.size(); i++) {
            ConnectionHandlerImpl ch = cImpl.getConnectionHandler(i);
            if (ch.protocol.logedIn) {
                cImpl.send(i, message);
            }
        }
    }

    public void ERRORHandle(byte[] message) {
        cImpl.send(connectionId, message);
    }

    public void ACKHandle(byte[] message) {
        cImpl.send(connectionId, message);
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

    // helper function that turns hex bytes into string.
    public static byte[] hexStringToByteArray(String hexString) {
        int len = hexString.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hexString.charAt(i), 16) << 4)
                    + Character.digit(hexString.charAt(i + 1), 16));
        }
        return data;
    }

    public int bytesToInt(byte[] bytes) {
        return ((bytes[0] & 0xFF) << 8) | (bytes[1] & 0xFF);
    }

    public boolean addUser(String userName) {
        for (int i = 0; i < usersList.size(); i++) {
            if (userName.equals(usersList.get(i)))
                return false; //already exist
        }
        usersList.add(userName);
        return true;
    }

    public void setUserList(List<String> usersList) {
        this.usersList = usersList;
    }

    public void setServer(TftpServer server) {
        this.server = server;
    }

    //helper function that turns int into byte array with length 2.
    private static byte[] intToHexByteArray(int number) {
        byte[] byteArray = new byte[2];
        byteArray[0] = (byte) ((number >> 8) & 0xFF);
        byteArray[1] = (byte) (number & 0xFF);
        return byteArray;
    }

    public void unknownOpCode() {
        String error = " Illegal TFTP operation";
        byte[] errorBytes = error.getBytes(StandardCharsets.UTF_8);
        byte[] errorMsg = new byte[errorBytes.length + 5];
        errorMsg[0] = 0;
        errorMsg[1] = 5;
        errorMsg[2] = 0;
        errorMsg[3] = 4;
        errorMsg[errorMsg.length - 1] = 0;
        for (int i = 0; i < errorBytes.length; i++) {
            errorMsg[i + 4] = errorBytes[i];
        }
        ERRORHandle(errorMsg);

    }

    public void sendDataBlock(byte[] message) {
        if (indexForData > 0) {
            byte[] dataHandleMsg = new byte[dataToSend[indexForData].length + 6];
            dataHandleMsg[0] = 0;
            dataHandleMsg[1] = 3;
            byte[] packetSizeByte = intToHexByteArray(dataToSend[indexForData].length);
            dataHandleMsg[2] = packetSizeByte[0];
            dataHandleMsg[3] = packetSizeByte[1];
            byte[] blockNumberByte = intToHexByteArray(blockNumber);
            dataHandleMsg[4] = blockNumberByte[0];
            dataHandleMsg[5] = blockNumberByte[1];
            for (int i = 0; i < dataToSend[indexForData].length; i++) {
                dataHandleMsg[i + 6] = dataToSend[indexForData][i];
            }
            DATAHandle(dataHandleMsg);
            if (dataToSend[indexForData].length < 512) {
                server.filesInProcess.remove(fileNameRRQ);
            }
            indexForData++;
            if (indexForData == dataToSend.length) {
                indexForData = 0;
            }
        }
        else {
            blockNumber = 1;
        }
    }

    public void recieveData(byte[] message) {
        byte[] sizeBytes = Arrays.copyOfRange(message, 2, 4);//Packet size
        int currentBlock = bytesToInt(Arrays.copyOfRange(message, 4, 6));
        int packetSize = bytesToInt(sizeBytes);
        byte[] dataBytes = Arrays.copyOfRange(message, 6, message.length);
        try (FileOutputStream fos = new FileOutputStream(file, true)) {
            fos.write(dataBytes);
        } catch (IOException e) { e.printStackTrace(); }

        byte[] ackMsg = new byte[4];
        ackMsg[0] = 0;
        ackMsg[1] = 4;
        byte[] blockNumberBytes = intToHexByteArray(currentBlock);
        ackMsg[2] = blockNumberBytes[0];
        ackMsg[3] = blockNumberBytes[1];
        ACKHandle(ackMsg);
        if(packetSize < 512) {
            byte[] filenameBytes = file.getName().getBytes(StandardCharsets.UTF_8);
            String filename = new String(filenameBytes, StandardCharsets.UTF_8);
            byte[] bcastMsg = new byte[filenameBytes.length + 4];
            bcastMsg[0] = 0;
            bcastMsg[1] = 9;
            bcastMsg[2] = 1;
            bcastMsg[bcastMsg.length - 1] = 0;
            for (int i = 0; i < filenameBytes.length; i++) {
                bcastMsg[i + 3] = filenameBytes[i];
            }
            BCASTHandle(bcastMsg);
            server.filesInProcess.remove(filename);
        }
    }
}
