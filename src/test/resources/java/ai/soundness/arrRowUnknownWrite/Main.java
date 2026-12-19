public class Main {
    public static void main(String[] args) {
        int[][] g=new int[3][2];
        int[] r=g[0];
        g[args.length%3][1]=8;
        if(r[1]==8){
            System.out.println("MARK1");
        }
        if(g[0][1]==0){
            System.out.println("MARK2");
        }
        if(g[1][1]==8){
            System.out.println("MARK3");
        }
    }
}
