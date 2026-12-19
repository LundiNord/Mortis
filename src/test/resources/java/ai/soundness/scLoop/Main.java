public class Main {
    static int n;
    static boolean nx(){
        n++;
        return n<3;
    }
    public static void main(String[] args) {
        int i=0;
        while(i<2&&nx()){
            i++;
        }
        if(n==2){
            System.out.println("MARK1");
        }
        if(i==2){
            System.out.println("MARK2");
        }
    }
}
