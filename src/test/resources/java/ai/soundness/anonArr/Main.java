public class Main {
    public static void main(String[] args) {
        int[] a=new int[1];
        Runnable r=new Runnable(){
            public void run(){
                a[0]=5;
            }
        };
        r.run();
        if(a[0]==5){
            System.out.println("MARK1");
        }
    }
}
