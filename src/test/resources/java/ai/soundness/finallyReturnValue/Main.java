public class Main {
    static int f(){
        int x=1;
        try{
            return x;
        }finally{
            x=5;
        }
    }
    public static void main(String[] args) {
        if(f()==1){
            System.out.println("MARK1");
        }
    }
}
