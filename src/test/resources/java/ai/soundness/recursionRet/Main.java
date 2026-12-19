public class Main {
    static int f(int k){
        if(k<=0){
            return 0;
        }
        return f(k-1)+1;
    }
    public static void main(String[] args) {
        if(f(2)==2){
            System.out.println("MARK1");
        }
    }
}
