import java.net.*;
import java.io.*;
import java.util.HashMap;
import java.util.Scanner;

public class Router {

    private String routerName;
    private HashMap<String, Integer> routingTable;

    public Router(String name) {
        this.routerName = name;
        this.routingTable = new HashMap<String, Integer>();
        this.routingTable.put(this.routerName, 0);
        System.out.println(this.routerName + " has been turned on.");
    }

    public void printTable() {
        System.out.println("\n--- Routing Table for " + this.routerName + " ---");
        for (String destination : routingTable.keySet()) {
            int distance = routingTable.get(destination);
            System.out.println("Destination: " + destination + " | Distance: " + distance + " hops");
        }
        System.out.println("---------------------------------\n");
    }

    //listening
    public void startListening(int port) {
        Thread serverThread = new Thread(new Runnable() {
            public void run() {
                try {
                    ServerSocket ss = new ServerSocket(port);
                    while (true) {
                        Socket s = ss.accept();
                        DataInputStream in = new DataInputStream(new BufferedInputStream(s.getInputStream()));
                        
                        String message = in.readUTF();
                        processUpdate(message);
                        
                        s.close();
                        in.close();
                    }
                } catch (IOException e) {
                    System.out.println("Server error: " + e);
                }
            }
        });
        serverThread.start();
    }

    //the sender
    public void sendUpdate(int destinationPort) {
        try {
            Socket s = new Socket("127.0.0.1", destinationPort);
            DataOutputStream out = new DataOutputStream(s.getOutputStream());

            String messageToSend = this.routerName + "|";
            for (String dest : routingTable.keySet()) {
                messageToSend = messageToSend + dest + ":" + routingTable.get(dest) + ",";
            }

            out.writeUTF(messageToSend);
            System.out.println(">>> " + this.routerName + " successfully sent update to port " + destinationPort);
            
            out.close();
            s.close();
        } catch (IOException e) {
            System.out.println(">>> ERROR: Could not reach neighbor on port " + destinationPort + ". Are they turned on?");
        }
    }

    //processing
    public void processUpdate(String message) {
        String[] parts = message.split("\\|");
        String senderName = parts[0];
        String[] routingEntries = parts[1].split(",");

        boolean tableChanged = false;

        for (String entry : routingEntries) {
            if (entry.isEmpty()) continue; 
            
            String[] data = entry.split(":");
            String destination = data[0];
            int neighborDistance = Integer.parseInt(data[1]);

            int myDistanceToDest = neighborDistance + 1;

            if (!this.routingTable.containsKey(destination)) {
                this.routingTable.put(destination, myDistanceToDest);
                tableChanged = true;
            } else {
                if (myDistanceToDest < this.routingTable.get(destination)) {
                    this.routingTable.put(destination, myDistanceToDest);
                    tableChanged = true;
                }
            }
        }

        if (tableChanged) {
            System.out.println("\n>>> SUCCESS! " + this.routerName + " learned new routes from " + senderName + "!");
            printTable();
        } else {
            System.out.println("\n>>> " + this.routerName + " checked update from " + senderName + ", but already knows the best routes.");
        }
    }

    //the Main Menu
    public static void main(String[] args) {
        Scanner keyboard = new Scanner(System.in);

        System.out.println("=== DISTANCE VECTOR ROUTER SIMULATION ===");
        System.out.print("Enter Router Name (Example: Router A): ");
        String name = keyboard.nextLine();

        System.out.print("Enter Listening Port (Example: 5000): ");
        int myPort = Integer.parseInt(keyboard.nextLine());

        //turn on the router and open its ears
        Router myRouter = new Router(name);
        myRouter.startListening(myPort);

        System.out.println("\n[ROUTER IS LIVE]");
        System.out.println("Type 'print' to see the routing table.");
        System.out.println("Type a port number (like 5001) to send your table to a neighbor.");
        System.out.println("Type 'quit' to exit.");

        //loop to keep asking the user what to do
        while (true) {
            System.out.print("\nCommand: ");
            String input = keyboard.nextLine();

            if (input.equalsIgnoreCase("quit")) {
                System.exit(0);
            } else if (input.equalsIgnoreCase("print")) {
                myRouter.printTable();
            } else {
                try {
                    //try to turn the input into a port number and send an update
                    int targetPort = Integer.parseInt(input);
                    myRouter.sendUpdate(targetPort);
                } catch (NumberFormatException e) {
                    System.out.println("Invalid command. Please type 'print', 'quit', or a port number.");
                }
            }
        }
    }
}
