public class Main {
    static int n;
    void inc(){
        n++;
    }
    public static void main(String[] args) {
        new Main().inc();
        new Main().inc();
        if(n==2){
            System.out.println("MARK1");
        }
    }
}
