package com.mygame.backend.generation;

import java.util.ArrayList;
import java.util.Random;

public class TrackGenerator {
    //private final GridPoint points[] = {new GridPoint(1, 1), new GridPoint(1, 2), new GridPoint(1, 3),
    //                                    new GridPoint(2, 3), new GridPoint(3, 3), new GridPoint(4, 3),
    //                                    new GridPoint(4, 2), new GridPoint(4, 1), new GridPoint(3, 1),
    //                                    new GridPoint(2, 1)};

    private final int width;
    private final int height;
    private final int perimeter;
    private ArrayList<GridPoint> points = new ArrayList<GridPoint>();


    private boolean modifyTrack(){
        Random random = new Random();
        int offset = random.nextBoolean() ? 1 : -1;
        int firstPoint = random.nextInt(points.size() - 3) + 2;
        int secondPoint = firstPoint + 1;

        //This is where I'm getting the points to modify from the points ArrayList/Index
        GridPoint firstModify = points.get(firstPoint);
        GridPoint secondModify = points.get(secondPoint);

        int xDif = secondModify.getX() - firstModify.getX();
        int yDif = secondModify.getY() - firstModify.getY();

        Direction direction = getTrackDirection(xDif, yDif);

        GridPoint potential1;
        GridPoint potential2;


        switch(direction){
            case UP:
            case DOWN:
                potential1 = new GridPoint(firstModify.getX() + offset, firstModify.getY());
                potential2 = new GridPoint(secondModify.getX() + offset, secondModify.getY());
                break;

            case LEFT:
            case RIGHT:
                potential1 = new GridPoint(firstModify.getX(), firstModify.getY() + offset);
                potential2 = new GridPoint(secondModify.getX(), secondModify.getY() + offset);
                break;


            default:    // Without this the below if statement wouldn't work, error is through around potential1 and 2
                return false;
        }

        if(!isOccupied(potential1) && !isOccupied(potential2)){
            points.add(firstPoint + 1, potential1);
            points.add(secondPoint + 1, potential2);

            return true;
        }

        return false;
    }

    private Direction getTrackDirection(int xDif, int yDif){
        if(xDif == 1 && yDif == 0){
            return Direction.RIGHT;
        }
        else if(xDif == (-1) && yDif == 0){
            return Direction.LEFT;
        }
        else if(xDif == 0 && yDif == 1){
            return Direction.UP;
        }
        else{
            return Direction.DOWN;
        }
    }

    // This is checking to see if a particular point is already occupied,
    // meaning no collisions of the generated road
    private boolean isOccupied(GridPoint point){
        for(int i = 0; i < points.size(); i++){
            if(points.get(i).getX() == point.getX() && points.get(i).getY() == point.getY()){
                return true;
            }
        }

        return false;
    }

    private boolean trackValidator(){
        boolean validationStatus = true;
        for(int i = 0; i < points.size() - 1; i++){
            int xDif = points.get(i + 1).getX() - points.get(i).getX();
            int yDif = points.get(i + 1).getY() - points.get(i).getY();
            int distance = Math.abs(xDif) + Math.abs(yDif);

            // via the Manhattan distance formula, if it's not 1 it's not adjacent/touching
            if(distance != 1){
                validationStatus = false;
            }
        }

        return validationStatus;
    }


    public TrackGenerator(int width, int height){
        this.width = width;
        this.height = height;
        perimeter = ((2 * width) + (2 * height)) - 4;

        int desiredModifications = 25;
        int maxAttempts = 125;

        int successfulModifications = 0;
        int attempts = 0;

        fillGridPoints();
        do{
            if(modifyTrack()){
                successfulModifications = successfulModifications + 1;
            }

            attempts = attempts + 1;
        }while(desiredModifications > successfulModifications && maxAttempts > attempts);

        if(!trackValidator()){
            throw new IllegalStateException("Generated Track Is Invalid.");
        }

    }

    public ArrayList<GridPoint> getPoints(){
        return points;
    }

    public GridPoint accessIndex(int i){
        return points.get(i);
    }

    public void fillGridPoints(){
        //for(int i = 0; i < width; i++){
        //    for(int j = 0; j < height; j++){
        //        if(i == 0 || i == width - 1 || j == 0 || j == height - 1){
        //            points.add(new GridPoint(i, j));
        //        }
        //    }
        //}

        // Generating the first section (upwards)
        for(int i = 0; i < height; i++){
            points.add(new GridPoint(0, i));
        }

        // Generating the second section (to the left ->)
        for(int i = 0; i < width - 1; i++){
            points.add(new GridPoint(i + 1, height - 1));
        }

        for(int i = height - 1; i > 0; i--){
            points.add(new GridPoint(width - 1, i - 1));
        }

        for(int i = width - 1; i > 1; i--){
            points.add(new GridPoint(i - 1, 0));
        }
    }

    public RoadType classifyRoadSegment(int i){
        int size = points.size();

        GridPoint current = points.get(i);
        GridPoint next = points.get((i + 1) % size); // This and the next is what is responsible for looping back around
        GridPoint previous = points.get((i - 1 + size) % size);

        Direction entry = getTrackDirection(current.getX() - previous.getX(), current.getY() - previous.getY());
        Direction exit = getTrackDirection(next.getX() - current.getX(), next.getY() - current.getY());

        if((entry == Direction.UP && exit == Direction.UP) || (entry == Direction.DOWN && exit == Direction.DOWN)){
            return RoadType.VERTICAL;
        }
        else if((entry == Direction.LEFT && exit == Direction.LEFT) || (entry == Direction.RIGHT && exit == Direction.RIGHT)){
            return RoadType.HORIZONTAL;
        }
        else if((entry == Direction.UP && exit == Direction.RIGHT) || (entry == Direction.LEFT && exit == Direction.DOWN)){
            return RoadType.UP_RIGHT;
        }
        else if((entry == Direction.RIGHT && exit == Direction.DOWN) || (entry == Direction.UP && exit == Direction.LEFT)){
            return RoadType.UP_LEFT;
        }
        else if((entry == Direction.DOWN && exit == Direction.LEFT) || (entry == Direction.RIGHT && exit == Direction.UP)){
            return RoadType.DOWN_LEFT;
        }
        else if((entry == Direction.LEFT && exit == Direction.UP )|| (entry == Direction.DOWN && exit == Direction.RIGHT)){
            return RoadType.DOWN_RIGHT;
        }

        //return null;
        throw new IllegalStateException("Invalid Road Configuration");
    }
}
