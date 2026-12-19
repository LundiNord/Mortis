public class Main {
    static int n;
    public static void main(String[] args) {
        java.util.List.of(1,2).stream().forEach(x->n++);
        if(n==2){
            System.out.println("MARK1");
        }
    }
}
