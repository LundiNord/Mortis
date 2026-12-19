public class Main {
    static void a(int k){
        if(k==0){
            System.out.println("MARK1");
        }else{
            b(k-1);
        }
    }
    static void b(int k){
        if(k==0){
            System.out.println("MARK2");
        }else{
            a(k-1);
        }
    }
    public static void main(String[] args) {
        a(2);
        a(3);
    }
}
