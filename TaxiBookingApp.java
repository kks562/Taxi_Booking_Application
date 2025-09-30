    import com.google.gson.Gson;
    import com.google.gson.GsonBuilder;
    import com.google.gson.reflect.TypeToken;

    import java.io.*;
    import java.util.*;
    import java.util.concurrent.*;

    // ------------------- TAXI CLASS -------------------
    class Taxi {
        private int id;
        private String driverName;
        private boolean available;
        private int currentLocation;
        private double ratingSum = 0;
        private int ratingCount = 0;

        public Taxi(int id, String driverName, int currentLocation) {
            this.id = id;
            this.driverName = driverName;
            this.currentLocation = currentLocation;
            this.available = true;
        }

        public int getId() { return id; }
        public String getDriverName() { return driverName; }
        public int getLocation() { return currentLocation; }
        public boolean isAvailable() { return available; }
        public void setAvailable(boolean available) { this.available = available; }
        public void setLocation(int loc) { this.currentLocation = loc; }

        public void addRating(int r) {
            ratingSum += r;
            ratingCount++;
        }

        public double getAverageRating() {
            return ratingCount == 0 ? 0 : ratingSum / ratingCount;
        }

        @Override
        public String toString() {
            return "Taxi ID: " + id + ", Driver: " + driverName + ", Location: " + currentLocation + ", Available: " + available;
        }
    }

    // ------------------- CUSTOMER CLASS -------------------
    class Customer {
        private String name;
        private int currentLocation;

        public Customer(String name, int currentLocation) {
            this.name = name;
            this.currentLocation = currentLocation;
        }

        public String getName() { return name; }
        public int getCurrentLocation() { return currentLocation; }
    }

    // ------------------- BOOKING CLASS -------------------
    class Booking {
        private Customer customer;
        private Taxi taxi;
        private int destination;
        private int fare;

        public Booking(Customer customer, Taxi taxi, int destination) {
            this.customer = customer;
            this.taxi = taxi;
            this.destination = destination;
            this.fare = calcFare(destination, customer.getCurrentLocation());
        }

        public int calcFare(int d, int s) { return Math.abs(d - s) * 10; }
        public Taxi getTaxi() { return taxi; }

        @Override
        public String toString() {
            return "Booking [Customer=" + customer.getName() +
                    ", Taxi=" + taxi.getId() +
                    ", From=" + customer.getCurrentLocation() +
                    ", To=" + destination +
                    ", Fare=₹" + fare + "]";
        }

        public void completeBooking() {
            System.out.println("\nTaxi " + taxi.getId() + " booked by " + customer.getName() +
                    " from " + customer.getCurrentLocation() + " to " + destination);
            System.out.println("Fare: ₹" + fare);

            taxi.setAvailable(false);

            int distance = Math.abs(destination - customer.getCurrentLocation());
            int travelTime = Math.max(1, distance / 10);

            new Thread(() -> {
                try { Thread.sleep(travelTime * 1000); } 
                catch (InterruptedException e) { e.printStackTrace(); }

                taxi.setLocation(destination);
                taxi.setAvailable(true);
                System.out.println("✅ Taxi " + taxi.getId() + " has reached destination!");
                System.out.println("👉 Please provide rating in USER MENU (option 4).");

                TaxiBookingApp.ratingQueue.add(this);
                TaxiBookingApp.saveAllData();
            }).start();
        }
    }

    // ------------------- TAXI SERVICE CLASS -------------------
    class TaxiService {
        private List<Taxi> taxis = new ArrayList<>();
        private List<Booking> rideHistory = new ArrayList<>();
        private Gson gson = new GsonBuilder().setPrettyPrinting().create();

        private final String    taxiFile = "taxis.json";
        private final String bookingFile = "bookings.json";

        // ------------------- Load taxis from JSON -------------------
        public void loadTaxis() {
            try (FileReader reader = new FileReader(taxiFile)) {
                taxis = gson.fromJson(reader, new TypeToken<List<Taxi>>(){}.getType());
                if (taxis == null) taxis = new ArrayList<>();
            } catch (IOException e) {
                taxis = new ArrayList<>();
            }
        }

        // ------------------- Load bookings from JSON -------------------
        public void loadBookings() {
            try (FileReader reader = new FileReader(bookingFile)) {
                rideHistory = gson.fromJson(reader, new TypeToken<List<Booking>>(){}.getType());
                if (rideHistory == null) rideHistory = new ArrayList<>();
            } catch (IOException e) {
                rideHistory = new ArrayList<>();
            }
        }

        // ------------------- Save taxis to JSON -------------------
        public void saveTaxis() {
            try (FileWriter writer = new FileWriter(taxiFile)) {
                gson.toJson(taxis, writer);
            } catch (IOException e) { e.printStackTrace(); }
        }

        // ------------------- Save bookings to JSON -------------------
        public void saveBookings() {
            try (FileWriter writer = new FileWriter(bookingFile)) {
                gson.toJson(rideHistory, writer);
            } catch (IOException e) { e.printStackTrace(); }
        }

        // ------------------- Taxi Operations -------------------
        public void addTaxi(Taxi taxi) { taxis.add(taxi); saveTaxis(); }
        public void removeTaxi(int ID) {
            boolean removed = taxis.removeIf(t -> t.getId() == ID);
            if (removed) { System.out.println("✅ Taxi removed."); saveTaxis(); }
            else System.out.println("❌ Taxi not found.");
        }

        public Taxi isTaxiAvailable(Customer customer) {
            int minDistance = Integer.MAX_VALUE;
            Taxi nearest = null;
            for (Taxi taxi : taxis) {
                if (taxi.isAvailable()) {
                    int dist = Math.abs(taxi.getLocation() - customer.getCurrentLocation());
                    if (dist < minDistance) { minDistance = dist; nearest = taxi; }
                }
            }
            return nearest;
        }

        public void bookTaxi(Customer customer, int d) {
            Taxi taxi = isTaxiAvailable(customer);
            if (taxi != null) {
                Booking booking = new Booking(customer, taxi, d);
                booking.completeBooking();
                rideHistory.add(booking);
                saveBookings();
            } else System.out.println("❌ Sorry, no taxis available.");
        }

        public void showRideHistory() { rideHistory.forEach(System.out::println); }
        public void showDriverRatings() { taxis.forEach(t -> System.out.printf("Taxi ID: %d, Driver: %s, Avg Rating: %.2f%n",
                t.getId(), t.getDriverName(), t.getAverageRating())); }
        public void showTaxis() { taxis.forEach(System.out::println); }

        public List<Taxi> getTaxis() { return taxis; }
        public List<Booking> getRideHistory() { return rideHistory; }
    }

    // ------------------- MAIN CLASS -------------------
    public class TaxiBookingApp {
        public static BlockingQueue<Booking> ratingQueue = new LinkedBlockingQueue<>();
        public static TaxiService ts = new TaxiService();

        public static void saveAllData() {
            ts.saveTaxis();
            ts.saveBookings();
        }

        public static void main(String[] args) {
            Scanner sc = new Scanner(System.in);
            ts.loadTaxis();
            ts.loadBookings();

            String password = "A";

            while (true) {
                System.out.println("\nWelcome to Taxi Booking Application");
                System.out.println("1. ADMIN MODE\n2. USER MODE");
                int ch = sc.nextInt(); sc.nextLine();

                switch (ch) {
                    case 1:
                        System.out.print("Enter Admin Password: ");
                        if (!sc.nextLine().equals(password)) { System.out.println("❌ Incorrect."); break; }
                        boolean adminRunning = true;
                        while (adminRunning) {
                            System.out.println("\n--- ADMIN MENU ---");
                            System.out.println("1. Add Taxi\n2. Remove Taxi\n3. Log History\n4. Driver Ratings\n5. EXIT");
                            int x = sc.nextInt(); sc.nextLine();
                            switch (x) {
                                case 1:
                                    System.out.print("Enter Taxi ID, Driver Name, Location: ");
                                    int id = sc.nextInt(); sc.nextLine();
                                    String driver = sc.nextLine();
                                    int loc = sc.nextInt();
                                    ts.addTaxi(new Taxi(id, driver, loc));
                                    break;
                                case 2:
                                    System.out.print("Enter Taxi ID to remove: ");
                                    ts.removeTaxi(sc.nextInt());
                                    break;
                                case 3: ts.showRideHistory(); break;
                                case 4: ts.showDriverRatings(); break;
                                case 5: adminRunning = false; break;
                                default: System.out.println("Invalid choice!"); break;
                            }
                        }
                        break;

                    case 2:
                        boolean userRunning = true;
                        while (userRunning) {
                            System.out.println("\n--- USER MENU ---");
                            System.out.println("1. Show All Taxis\n2. Book a Taxi\n3. Exit\n4. Rate Completed Rides");
                            int choice = sc.nextInt(); sc.nextLine();

                            switch (choice) {
                                case 1: ts.showTaxis(); break;
                                case 2:
                                    System.out.print("Enter Your Name: ");
                                    String name = sc.nextLine();
                                    System.out.print("Enter Current Location: ");
                                    int L = sc.nextInt();
                                    System.out.print("Enter Destination: ");
                                    int d = sc.nextInt();
                                    ts.bookTaxi(new Customer(name, L), d);
                                    break;
                                case 3: userRunning = false; break;
                                case 4:
                                    Booking b = ratingQueue.poll();
                                    if (b != null) {
                                        System.out.print("Rate driver (1-5) for Taxi " + b.getTaxi().getId() + ": ");
                                        b.getTaxi().addRating(sc.nextInt());
                                        saveAllData();  
                                    } else System.out.println("No pending ratings.");
                                    break;
                                default: System.out.println("Invalid choice!"); break;
                            }   
                        }
                        break;

                    default: System.out.println("Invalid selection!"); break;
                }
            }
        }
    }
