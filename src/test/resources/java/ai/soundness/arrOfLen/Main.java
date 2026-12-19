public class Main {
    public static void main(String[] args) {
        int[] a=new int[args.length];
        if(a.length==0){
            System.out.println("MARK1");
        }
        for(int x:a){
            System.out.println("MARK2");
        }
        int[] b=new int[2];
        if(args.length>0){
            b=new int[3];
        }
        if(b.length==3){
            System.out.println("MARK3");
        }
        if(b.length==2){
            System.out.println("MARK4");
        }
    }
}
