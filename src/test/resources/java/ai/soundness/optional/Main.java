public class Main {
    public static void main(String[] args) {
        java.util.Optional<String> o=java.util.Optional.of("a");
        if(o.isPresent()){
            System.out.println("MARK1");
        }
        if(o.get().equals("a")){
            System.out.println("MARK2");
        }
    }
}
