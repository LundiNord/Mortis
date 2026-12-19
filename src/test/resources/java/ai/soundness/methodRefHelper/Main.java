public class Main {
    static void helper(int k){
        if(k==2){
            System.out.println("MARK1");
        }
    }
    public static void main(String[] args) {
        helper(1);
        java.util.List.of(2).forEach(Main::helper);
    }
}
