public class Main {
    public static void main(String[] args) {
        int[][] a=new int[2][];
        if(a[0]==null){
            System.out.println("MARK1");
        }
        a[1]=new int[]{4};
        if(a[1]!=null&&a[1][0]==4){
            System.out.println("MARK2");
        }
        int[] b=null;
        if(args.length>0){
            b=new int[2];
        }
        if(b==null){
            System.out.println("MARK3");
        }
        if(b!=null){
            System.out.println("MARK4");
        }
    }
}
