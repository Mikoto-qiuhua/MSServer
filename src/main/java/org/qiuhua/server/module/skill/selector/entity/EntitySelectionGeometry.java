package org.qiuhua.server.module.skill.selector.entity;

import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;

/**
 * 提供实体选择器使用的碰撞箱几何判定。
 */
final class EntitySelectionGeometry {

    private EntitySelectionGeometry() {
    }

    /**
     * 判断实体碰撞箱是否与球壳范围相交。
     *
     * @param entity 待判断实体
     * @param center 球心
     * @param minRadius 内半径
     * @param maxRadius 外半径
     * @return 碰撞箱是否与球壳相交
     */
    static boolean intersectsSphereShell(Entity entity, Pos center, double minRadius, double maxRadius) {
        Bounds bounds = bounds(entity);
        return distanceSquaredToBounds(center, bounds) <= maxRadius * maxRadius
                && farthestDistanceSquaredToBounds(center, bounds) >= minRadius * minRadius;
    }

    /**
     * 判断实体碰撞箱是否与前方扇形相交。
     *
     * @param entity 待判断实体
     * @param origin 扇形起点
     * @param direction 扇形中心方向
     * @param halfAngleDegrees 扇形半角
     * @param usePitch 是否计算俯仰角
     * @return 碰撞箱是否与扇形相交
     */
    static boolean intersectsCone(Entity entity, Pos origin, Vec direction, double halfAngleDegrees, boolean usePitch) {
        if (halfAngleDegrees >= 180.0) {
            return true;
        }
        Bounds bounds = bounds(entity);
        double cosine = Math.cos(Math.toRadians(halfAngleDegrees));
        for (Vec corner : bounds.corners()) {
            Vec offset = corner.sub(origin);
            if (!usePitch) {
                offset = new Vec(offset.x(), 0.0, offset.z());
            }
            if (offset.lengthSquared() == 0.0 || direction.dot(offset.normalize()) >= cosine) {
                return true;
            }
        }
        Vec leftBoundary = rotateYaw(direction, -halfAngleDegrees);
        Vec rightBoundary = rotateYaw(direction, halfAngleDegrees);
        double boundaryLength = origin.distance(entity.getPosition()) + bounds.maxY() - bounds.minY();
        return intersectsSegmentBounds(origin, origin.add(leftBoundary.mul(boundaryLength)), bounds)
                || intersectsSegmentBounds(origin, origin.add(rightBoundary.mul(boundaryLength)), bounds);
    }

    /**
     * 判断带半径线段是否与实体碰撞箱相交。
     *
     * @param entity 待判断实体
     * @param start 线段起点
     * @param end 线段终点
     * @param radius 线段半径
     * @return 胶囊体是否与碰撞箱相交
     */
    static boolean intersectsCapsule(Entity entity, Pos start, Pos end, double radius) {
        Bounds entityBounds = bounds(entity);
        double radiusSquared = radius * radius;
        if (intersectsSegmentBounds(start, end, entityBounds)) {
            return true;
        }
        if (distanceSquaredToBounds(start, entityBounds) <= radiusSquared
                || distanceSquaredToBounds(end, entityBounds) <= radiusSquared) {
            return true;
        }
        for (Segment edge : entityBounds.edges()) {
            if (distanceSquaredBetweenSegments(toVec(start), toVec(end), edge.start(), edge.end()) <= radiusSquared) {
                return true;
            }
        }
        return false;
    }

    private static boolean intersectsSegmentBounds(Pos start, Pos end, Bounds bounds) {
        Vec segment = end.sub(start).asVec();
        double[] startValues = {start.x(), start.y(), start.z()};
        double[] directionValues = {segment.x(), segment.y(), segment.z()};
        double[] minValues = {bounds.minX(), bounds.minY(), bounds.minZ()};
        double[] maxValues = {bounds.maxX(), bounds.maxY(), bounds.maxZ()};
        double enter = 0.0;
        double exit = 1.0;
        for (int index = 0; index < 3; index++) {
            if (Math.abs(directionValues[index]) < 1.0E-7) {
                if (startValues[index] < minValues[index] || startValues[index] > maxValues[index]) {
                    return false;
                }
                continue;
            }
            double first = (minValues[index] - startValues[index]) / directionValues[index];
            double second = (maxValues[index] - startValues[index]) / directionValues[index];
            enter = Math.max(enter, Math.min(first, second));
            exit = Math.min(exit, Math.max(first, second));
            if (enter > exit) {
                return false;
            }
        }
        return true;
    }

    private static double distanceSquaredToBounds(Pos point, Bounds bounds) {
        double x = clamp(point.x(), bounds.minX(), bounds.maxX());
        double y = clamp(point.y(), bounds.minY(), bounds.maxY());
        double z = clamp(point.z(), bounds.minZ(), bounds.maxZ());
        return point.distanceSquared(new Vec(x, y, z));
    }

    private static double farthestDistanceSquaredToBounds(Pos point, Bounds bounds) {
        double x = Math.max(Math.abs(point.x() - bounds.minX()), Math.abs(point.x() - bounds.maxX()));
        double y = Math.max(Math.abs(point.y() - bounds.minY()), Math.abs(point.y() - bounds.maxY()));
        double z = Math.max(Math.abs(point.z() - bounds.minZ()), Math.abs(point.z() - bounds.maxZ()));
        return x * x + y * y + z * z;
    }

    private static double distanceSquaredBetweenSegments(Vec firstStart, Vec firstEnd, Vec secondStart, Vec secondEnd) {
        Vec first = firstEnd.sub(firstStart);
        Vec second = secondEnd.sub(secondStart);
        Vec between = firstStart.sub(secondStart);
        double a = first.dot(first);
        double b = first.dot(second);
        double c = second.dot(second);
        double d = first.dot(between);
        double e = second.dot(between);
        double denominator = a * c - b * b;
        double firstParameter;
        double secondParameter;
        if (denominator < 1.0E-10) {
            firstParameter = 0.0;
            secondParameter = clamp(e / c, 0.0, 1.0);
        } else {
            firstParameter = clamp((b * e - c * d) / denominator, 0.0, 1.0);
            secondParameter = (b * firstParameter + e) / c;
            if (secondParameter < 0.0) {
                secondParameter = 0.0;
                firstParameter = clamp(-d / a, 0.0, 1.0);
            } else if (secondParameter > 1.0) {
                secondParameter = 1.0;
                firstParameter = clamp((b - d) / a, 0.0, 1.0);
            }
        }
        Vec firstPoint = firstStart.add(first.mul(firstParameter));
        Vec secondPoint = secondStart.add(second.mul(secondParameter));
        return firstPoint.distanceSquared(secondPoint);
    }

    private static Vec toVec(Pos position) {
        return new Vec(position.x(), position.y(), position.z());
    }

    private static Bounds bounds(Entity entity) {
        BoundingBox box = entity.getBoundingBox();
        Pos position = entity.getPosition();
        return new Bounds(position.x() + box.minX(), position.y() + box.minY(), position.z() + box.minZ(),
                position.x() + box.maxX(), position.y() + box.maxY(), position.z() + box.maxZ());
    }

    private static Vec rotateYaw(Vec direction, double degrees) {
        double radians = Math.toRadians(degrees);
        return new Vec(direction.x() * Math.cos(radians) - direction.z() * Math.sin(radians), direction.y(),
                direction.x() * Math.sin(radians) + direction.z() * Math.cos(radians)).normalize();
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private record Bounds(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {

        private Vec[] corners() {
            return new Vec[]{
                    new Vec(minX, minY, minZ), new Vec(minX, minY, maxZ),
                    new Vec(minX, maxY, minZ), new Vec(minX, maxY, maxZ),
                    new Vec(maxX, minY, minZ), new Vec(maxX, minY, maxZ),
                    new Vec(maxX, maxY, minZ), new Vec(maxX, maxY, maxZ)
            };
        }

        private Segment[] edges() {
            Vec[] corners = corners();
            return new Segment[]{
                    new Segment(corners[0], corners[1]), new Segment(corners[0], corners[2]),
                    new Segment(corners[0], corners[4]), new Segment(corners[1], corners[3]),
                    new Segment(corners[1], corners[5]), new Segment(corners[2], corners[3]),
                    new Segment(corners[2], corners[6]), new Segment(corners[3], corners[7]),
                    new Segment(corners[4], corners[5]), new Segment(corners[4], corners[6]),
                    new Segment(corners[5], corners[7]), new Segment(corners[6], corners[7])
            };
        }
    }

    private record Segment(Vec start, Vec end) {
    }
}
