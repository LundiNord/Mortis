public class Main {
    static int n;
    static int f(){
        try{
            return 1;
        }finally{
            n=2;
        }
    }
    public static void main(String[] args) {
        int r=f();
        if(n==2){
            System.out.println("MARK1");
        }
        if(r==1){
            System.out.println("MARK2");
        }
    }
}
